package com.byebye0316.core.user.service.impl;
import lombok.RequiredArgsConstructor;

import com.byebye0316.core.user.convert.AppUserConvert;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.tenant.constant.TenantConstants;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.user.dto.User;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.core.role.entity.SysRole;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.core.notification.event.NotificationEvent;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.user.mapper.AppUserMapper;
import com.byebye0316.core.role.mapper.SysRoleMapper;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.tenant.service.SysTenantService;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.common.utils.PasswordUtil;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

/**
 * @author byebye0316
 * @description 针对表【app_user(用户基本信息表)】的数据库操作Service实现
 * @createDate 2026-11-24 21:22:12
 */
@Service
@RequiredArgsConstructor
public class AppUserServiceImpl
        extends ServiceImpl<AppUserMapper, AppUser>
        implements AppUserService {
    private final AppUserConvert appUserConvert;
    private final SysTenantService sysTenantService;
    private final SysRoleService sysRoleService;
    private final SysRoleMapper sysRoleMapper;
    private final ApplicationEventPublisher eventPublisher;


    @Override
    public IPage<User.VO> page(PageRequest page, User.Query query) {
        return lambdaQuery()
                .like(StringUtils.hasText(query.keyword()), AppUser::getUsername, query.keyword())
                .eq(query.status() != null, AppUser::getStatus, query.status())
                .eq(StringUtils.hasText(query.tenantId()), AppUser::getTenantId, query.tenantId())
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(this::toVO);
    }

    @Override
    public User.VO detail(String id) {
        AppUser entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "用户不存在");
        }
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(User.CreateRequest request) {
        AppUser entity = appUserConvert.fromCreate(request);
        entity.setPasswordHash(PasswordUtil.encode(request.password()));
        entity.setNickname(StringUtils.hasText(request.nickname()) ? request.nickname() : request.username());
        entity.setTenantId(resolveCreateTenantId(request.tenantId()));
        save(entity);
        if (request.roleIds() != null && !request.roleIds().isEmpty()) {
            sysRoleService.bindUserRoles(entity.getId(), request.roleIds());
        }
        // 通知触发：新用户欢迎通知（异步落库+推送）
        eventPublisher.publishEvent(NotificationEvent.success(
                entity.getTenantId(),
                List.of(entity.getId()),
                "欢迎加入",
                "账号创建成功，开始体验吧！",
                "USER",
                entity.getId()
        ));
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(String id, User.UpdateRequest request) {
        AppUser entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "用户不存在");
        }
        String originalTenantId = entity.getTenantId();
        appUserConvert.update(request, entity);
        // 租户归属只允许平台超管调整；租户管理员传值会被忽略
        if (!isPlatformAdmin() || !StringUtils.hasText(request.tenantId())) {
            entity.setTenantId(originalTenantId);
        }
        boolean updated = updateById(entity);
        if (request.roleIds() != null) {
            sysRoleService.bindUserRoles(id, request.roleIds());
        }
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(String id) {
        boolean removed = removeById(id);
        if (removed) {
            sysRoleService.bindUserRoles(id, Collections.emptyList());
        }
        return removed;
    }

    @Override
    public AppUser getUserInfoById(String id) {
        if (!StringUtils.hasText(id)) {
            return null;
        }
        try {
            return getById(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 新建用户的租户归属：平台超管可指定，否则默认租户；租户管理员固定创建在本租户。 */
    private String resolveCreateTenantId(String requestTenantId) {
        if (!isPlatformAdmin()) {
            return TenantContextHolder.get();
        }
        if (StringUtils.hasText(requestTenantId)) {
            sysTenantService.requireEnabled(requestTenantId);
            return requestTenantId;
        }
        return TenantConstants.DEFAULT_TENANT_ID;
    }

    private boolean isPlatformAdmin() {
        return !TenantContextHolder.isPresent();
    }

    private User.VO toVO(AppUser entity) {
        entity.setTenantName(sysTenantService.getTenantName(entity.getTenantId()));
        User.VO vo = appUserConvert.toVO(entity);
        List<String> roleIds = sysRoleService.roleIdsOfUser(entity.getId());
        List<SysRole> roles = roleIds.isEmpty() ? List.of() : sysRoleMapper.selectBatchIds(roleIds);
        return new User.VO(
                vo.id(), vo.tenantId(), vo.tenantName(), vo.username(), vo.nickname(),
                vo.avatarUrl(), vo.email(), vo.phone(), vo.status(),
                roleIds,
                roles.stream().map(SysRole::getRoleName).toList(),
                vo.lastLoginTime(), vo.gmtCreate(), vo.gmtModified()
        );
    }
}
