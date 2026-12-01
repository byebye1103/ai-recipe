package com.byebye0316.core.quota.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.quota.dto.TokenQuota;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.core.quota.entity.UserTokenQuota;
import com.byebye0316.core.quota.entity.UserTokenQuotaLog;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.user.mapper.AppUserMapper;
import com.byebye0316.core.quota.mapper.UserTokenQuotaLogMapper;
import com.byebye0316.core.quota.mapper.UserTokenQuotaMapper;
import com.byebye0316.core.quota.props.QuotaProp;
import com.byebye0316.core.tenant.service.SysTenantService;
import com.byebye0316.core.quota.service.TokenQuotaService;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.common.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户 Token 额度管理实现。
 * 租户隔离：app_user / user_token_quota / user_token_quota_log 均带 tenant_id，
 * 由 MyBatis-Plus 租户拦截器按当前上下文过滤；平台超管无上下文时全量可见。
 */
@Service
@RequiredArgsConstructor
public class TokenQuotaServiceImpl
        extends ServiceImpl<UserTokenQuotaMapper, UserTokenQuota>
        implements TokenQuotaService {

    private static final int CHANGE_ADD = 1;
    private static final int CHANGE_DEDUCT = 2;
    private static final int CHANGE_INIT = 3;

    private final AppUserMapper appUserMapper;
    private final UserTokenQuotaLogMapper logMapper;
    private final SysTenantService sysTenantService;
    private final QuotaProp quotaProp;

    @Override
    public IPage<TokenQuota.VO> page(PageRequest page, TokenQuota.Query query) {
        LambdaQueryWrapper<AppUser> wrapper = new LambdaQueryWrapper<AppUser>()
                .eq(StringUtils.hasText(query.tenantId()), AppUser::getTenantId, query.tenantId())
                .and(StringUtils.hasText(query.keyword()), w -> w
                        .like(AppUser::getUsername, query.keyword())
                        .or()
                        .like(AppUser::getNickname, query.keyword()))
                .orderByAsc(AppUser::getUsername);
        IPage<AppUser> userPage = appUserMapper.selectPage(new Page<>(page.currentPage(), page.pageSize()), wrapper);

        List<String> userIds = userPage.getRecords().stream().map(AppUser::getId).toList();
        Map<String, UserTokenQuota> quotaByUser = userIds.isEmpty()
                ? Collections.emptyMap()
                : lambdaQuery().in(UserTokenQuota::getUserId, userIds)
                        .list()
                        .stream()
                        .collect(Collectors.toMap(UserTokenQuota::getUserId, Function.identity(), (a, b) -> a));

        List<TokenQuota.VO> vos = userPage.getRecords().stream().map(user -> {
            UserTokenQuota quota = quotaByUser.get(user.getId());
            long total = quota == null ? 0L : nvl(quota.getTotalQuota());
            long available = quota == null ? 0L : nvl(quota.getAvailableQuota());
            return new TokenQuota.VO(
                    quota == null ? null : quota.getId(),
                    user.getId(),
                    user.getUsername(),
                    user.getNickname(),
                    user.getTenantId(),
                    sysTenantService.getTenantName(user.getTenantId()),
                    total,
                    available,
                    Math.max(0L, total - available),
                    quota == null ? null : quota.getGmtModified()
            );
        }).toList();

        IPage<TokenQuota.VO> result = new Page<>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        result.setRecords(vos);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjust(TokenQuota.AdjustRequest request) {
        requireQuotaManager();
        AppUser target = appUserMapper.selectById(request.userId());
        if (target == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "用户不存在");
        }
        if (TenantContextHolder.isPresent()
                && !TenantContextHolder.get().equals(target.getTenantId())) {
            throw new CustomerExpection(ErrorCode.USER_DISABLED, "无权调整其他租户用户额度");
        }

        UserTokenQuota quota = ensureQuota(request.userId(), target.getTenantId());
        long oldTotal = nvl(quota.getTotalQuota());
        long oldAvailable = nvl(quota.getAvailableQuota());
        long used = Math.max(0L, oldTotal - oldAvailable);
        long newTotal = Math.max(used, oldTotal + request.delta());
        long newAvailable = newTotal - used;

        quota.setTotalQuota(newTotal);
        quota.setAvailableQuota(newAvailable);
        updateById(quota);

        int changeType = request.delta() >= 0 ? CHANGE_ADD : CHANGE_DEDUCT;
        writeLog(quota, target.getTenantId(), changeType,
                Math.abs(newTotal - oldTotal), oldTotal, newTotal, oldAvailable, newAvailable, request.remark());
    }

    @Override
    public IPage<TokenQuota.LogVO> logs(PageRequest page, String userId) {
        LambdaQueryWrapper<UserTokenQuotaLog> wrapper = new LambdaQueryWrapper<UserTokenQuotaLog>()
                .eq(StringUtils.hasText(userId), UserTokenQuotaLog::getUserId, userId)
                .orderByDesc(UserTokenQuotaLog::getGmtCreate);
        IPage<UserTokenQuotaLog> logPage = logMapper.selectPage(new Page<>(page.currentPage(), page.pageSize()), wrapper);

        List<String> userIds = logPage.getRecords().stream()
                .map(UserTokenQuotaLog::getUserId).distinct().toList();
        Map<String, String> nameByUser = userIds.isEmpty()
                ? Collections.emptyMap()
                : appUserMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(AppUser::getId,
                                u -> StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername(),
                                (a, b) -> a));

        List<TokenQuota.LogVO> vos = logPage.getRecords().stream().map(log ->
                new TokenQuota.LogVO(
                        log.getId(), log.getUserId(), nameByUser.get(log.getUserId()),
                        log.getChangeType(), log.getChangeAmount(),
                        log.getBeforeTotal(), log.getAfterTotal(),
                        log.getBeforeAvailable(), log.getAfterAvailable(),
                        log.getOperatorName(), log.getRemark(), log.getGmtCreate()
                )).toList();

        IPage<TokenQuota.LogVO> result = new Page<>(logPage.getCurrent(), logPage.getSize(), logPage.getTotal());
        result.setRecords(vos);
        return result;
    }

    @Override
    public long availableOf(String userId) {
        UserTokenQuota quota = lambdaQuery().eq(UserTokenQuota::getUserId, userId).one();
        return quota == null ? 0L : nvl(quota.getAvailableQuota());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void consume(String userId, long tokens) {
        if (tokens <= 0) {
            return;
        }
        UserTokenQuota quota = lambdaQuery().eq(UserTokenQuota::getUserId, userId).one();
        if (quota == null) {
            return;
        }
        long newAvailable = Math.max(0L, nvl(quota.getAvailableQuota()) - tokens);
        quota.setAvailableQuota(newAvailable);
        updateById(quota);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserTokenQuota ensureQuota(String userId, String tenantId) {
        UserTokenQuota quota = lambdaQuery().eq(UserTokenQuota::getUserId, userId).one();
        if (quota != null) {
            return quota;
        }
        quota = UserTokenQuota.builder()
                .userId(userId)
                .tenantId(tenantId)
                .totalQuota(0L)
                .availableQuota(0L)
                .build();
        save(quota);
        return quota;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void initForRegister(String userId, String tenantId) {
        UserTokenQuota quota = lambdaQuery().eq(UserTokenQuota::getUserId, userId).one();
        if (quota != null) {
            return;
        }
        long initial = Math.max(0L, quotaProp.getRegisterDefaultTokens());
        quota = UserTokenQuota.builder()
                .userId(userId)
                .tenantId(tenantId)
                .totalQuota(initial)
                .availableQuota(initial)
                .build();
        save(quota);

        logMapper.insert(UserTokenQuotaLog.builder()
                .tenantId(tenantId)
                .quotaId(quota.getId())
                .userId(userId)
                .changeType(CHANGE_INIT)
                .changeAmount(initial)
                .beforeTotal(0L)
                .afterTotal(initial)
                .beforeAvailable(0L)
                .afterAvailable(initial)
                .operatorId("system")
                .operatorName("系统")
                .remark("注册赠送初始额度")
                .build());
    }

    private void writeLog(UserTokenQuota quota, String tenantId, int changeType, long amount,
                          long beforeTotal, long afterTotal, long beforeAvailable, long afterAvailable,
                          String remark) {
        logMapper.insert(UserTokenQuotaLog.builder()
                .tenantId(tenantId)
                .quotaId(quota.getId())
                .userId(quota.getUserId())
                .changeType(changeType)
                .changeAmount(amount)
                .beforeTotal(beforeTotal)
                .afterTotal(afterTotal)
                .beforeAvailable(beforeAvailable)
                .afterAvailable(afterAvailable)
                .operatorId(currentUserId())
                .operatorName(currentUserName())
                .remark(remark)
                .build());
    }

    private void requireQuotaManager() {
        if (SecurityUtil.hasRole("SUPER_ADMIN")) {
            return;
        }
        if (TenantContextHolder.isPresent() && SecurityUtil.hasRole("TENANT_ADMIN")) {
            return;
        }
        throw new CustomerExpection(ErrorCode.USER_DISABLED, "无额度调整权限");
    }

    private String currentUserId() {
        return CurrentUser.getUserId();
    }

    private String currentUserName() {
        AppUser user = CurrentUser.get();
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private static long nvl(Long value) {
        return value == null ? 0L : value;
    }
}
