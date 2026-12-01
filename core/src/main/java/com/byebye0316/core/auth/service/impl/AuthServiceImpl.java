package com.byebye0316.core.auth.service.impl;

import com.byebye0316.common.constant.RedisKey;
import com.byebye0316.core.tenant.constant.TenantConstants;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.core.user.convert.AppUserConvert;
import com.byebye0316.core.user.dto.User;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.core.role.entity.SysRole;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.common.props.JwtProp;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.core.auth.service.AuthService;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.tenant.service.SysTenantService;
import com.byebye0316.core.quota.service.TokenQuotaService;
import com.byebye0316.core.notification.event.NotificationEvent;
import com.byebye0316.common.utils.CaptchaUtil;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.common.utils.JwtUtil;
import com.byebye0316.common.utils.PasswordUtil;
import com.byebye0316.common.utils.RedissonUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl
        implements AuthService {

    private static final long CAPTCHA_THRESHOLD = 3;
    private static final long LOCK_THRESHOLD = 5;
    private static final Duration FAIL_WINDOW = Duration.ofMinutes(10);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(10);
    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(5);

    private final AppUserService appUserService;
    private final AppUserConvert appUserConvert;
    private final SysTenantService sysTenantService;
    private final SysRoleService sysRoleService;
    private final TokenQuotaService tokenQuotaService;
    private final ApplicationEventPublisher eventPublisher;
    private final JwtUtil jwtUtil;
    private final JwtProp jwtProp;
    private final RedissonUtil redissonUtil;

    @Override
    public String login(User.LoginRequest request) {
        String ip = clientIp();
        String failKey = RedisKey.loginFail(request.username(), ip);
        String lockKey = RedisKey.loginLock(request.username(), ip);

        if (redissonUtil.exists(lockKey)) {
            throw new CustomerExpection(ErrorCode.ACCOUNT_LOCKED);
        }

        long failCount = redissonUtil.getCount(failKey);
        if (failCount >= CAPTCHA_THRESHOLD) {
            verifyCaptcha(request);
        }

        AppUser user = appUserService.lambdaQuery()
                                     .eq(AppUser::getUsername, request.username())
                                     .one();
        if (user == null || !PasswordUtil.matches(request.password(), user.getPasswordHash())) {
            long failures = redissonUtil.increment(failKey, FAIL_WINDOW);
            if (failures >= LOCK_THRESHOLD) {
                redissonUtil.set(lockKey, Boolean.TRUE, LOCK_DURATION);
                redissonUtil.delete(failKey);
                throw new CustomerExpection(ErrorCode.ACCOUNT_LOCKED);
            }
            throw new CustomerExpection(
                    ErrorCode.LOGIN_FAILED,
                    "用户名或密码错误，还可尝试 " + (LOCK_THRESHOLD - failures) + " 次"
            );
        }
        if (isDisabled(user)) {
            throw new CustomerExpection(ErrorCode.USER_DISABLED);
        }
        // 所属租户被停用时同样拒绝登录
        if (user.getTenantId() != null && !user.getTenantId().isBlank()) {
            sysTenantService.requireEnabled(user.getTenantId());
        }

        redissonUtil.delete(failKey);
        redissonUtil.delete(lockKey);
        if (request.captchaId() != null && !request.captchaId().isBlank()) {
            redissonUtil.delete(RedisKey.captcha(request.captchaId()));
        }

        appUserService.lambdaUpdate()
                      .eq(AppUser::getId, user.getId())
                      .set(AppUser::getLastLoginTime, LocalDateTime.now())
                      .update();

        String token = jwtUtil.generateToken(user.getId(), user.getUsername());
        redissonUtil.set(
                RedisKey.userToken(user.getId()),
                token,
                Duration.ofMinutes(jwtProp.getExpireMinutes())
        );
        return token;
    }

    @Override
    public User.CaptchaVo captcha() {
        CaptchaUtil.Captcha captcha = CaptchaUtil.generate();
        String captchaId = UUID.randomUUID().toString();
        redissonUtil.set(RedisKey.captcha(captchaId), captcha.code(), CAPTCHA_TTL);
        return new User.CaptchaVo(captchaId, captcha.image());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String register(User.RegisterRequest request) {
        AppUser exists = appUserService.lambdaQuery()
                                       .eq(AppUser::getUsername, request.username())
                                       .one();
        if (exists != null) {
            throw new CustomerExpection(ErrorCode.USER_EXISTS);
        }

        // 有邀请码则归属对应租户，否则归属默认租户
        String tenantId = TenantConstants.DEFAULT_TENANT_ID;
        if (request.inviteCode() != null && !request.inviteCode().isBlank()) {
            tenantId = sysTenantService.requireByInviteCode(request.inviteCode()).getId();
        }

        AppUser user = appUserConvert.fromCreate(new User.CreateRequest(
                request.username(), request.password(), request.username(),
                null, null, null, null, null, null));
        user.setPasswordHash(PasswordUtil.encode(request.password()));
        user.setTenantId(tenantId);
        appUserService.save(user);

        // 按配置赠送初始可用额度
        tokenQuotaService.initForRegister(user.getId(), tenantId);

        // 绑定所属租户的内置 USER 角色，保证登录后有可见菜单可跳转。
        // 建租户时已初始化该角色；存量租户缺失时兜底初始化。
        SysRole userRole = sysRoleService.findByTenantAndCode(tenantId, TenantConstants.DEFAULT_ROLE_CODE);
        if (userRole == null) {
            sysRoleService.ensureTenantRoles(tenantId);
            userRole = sysRoleService.findByTenantAndCode(tenantId, TenantConstants.DEFAULT_ROLE_CODE);
        }
        if (userRole != null) {
            sysRoleService.bindUserRoles(user.getId(), List.of(userRole.getId()));
        }

        // 欢迎通知：异步落库 + SSE 推送，与管理员建用户保持一致
        eventPublisher.publishEvent(NotificationEvent.success(
                tenantId,
                List.of(user.getId()),
                "欢迎加入",
                "账号注册成功，开始体验吧！",
                "USER",
                user.getId()
        ));

        return user.getId();
    }

    @Override
    public User.ProfileVo me() {
        AppUser user = CurrentUser.get();
        String tenantId = user.getTenantId();
        return new User.ProfileVo(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                tenantId,
                sysTenantService.getTenantName(tenantId),
                !TenantContextHolder.isPresent(),
                sysRoleService.roleCodesOfUser(user.getId()),
                sysRoleService.permsOfUser(user.getId())
        );
    }

    private void verifyCaptcha(User.LoginRequest request) {
        if (request.captchaId() == null || request.captchaId().isBlank()
                || request.captchaCode() == null || request.captchaCode().isBlank()) {
            throw new CustomerExpection(ErrorCode.CAPTCHA_REQUIRED);
        }
        String key = RedisKey.captcha(request.captchaId());
        Object stored = redissonUtil.get(key);
        redissonUtil.delete(key);
        if (!(stored instanceof String expected) || !expected.equalsIgnoreCase(request.captchaCode().trim())) {
            throw new CustomerExpection(ErrorCode.CAPTCHA_ERROR);
        }
    }

    private boolean isDisabled(AppUser user) {
        return !Integer.valueOf(1).equals(user.getStatus())
                || Integer.valueOf(1).equals(user.getIsDeleted());
    }

    private String clientIp() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return "unknown";
        }
        String forwarded = attributes.getRequest().getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String remote = attributes.getRequest().getRemoteAddr();
        return remote == null || remote.isBlank() ? "unknown" : remote;
    }
}
