package com.byebye0316.core.tenant.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.tenant.constant.TenantConstants;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.tenant.dto.Tenant;
import com.byebye0316.core.tenant.entity.SysTenant;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.tenant.mapper.SysTenantMapper;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.tenant.service.SysTenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SysTenantServiceImpl
        extends ServiceImpl<SysTenantMapper, SysTenant>
        implements SysTenantService {

    /** 租户名简单缓存：租户量小且变更低频，避免每次请求重复查询。 */
    private final Map<String, String> tenantNameCache = new ConcurrentHashMap<>();
    private final SysRoleService sysRoleService;

    @Override
    public IPage<Tenant.VO> page(PageRequest page, Tenant.Query query) {
        return lambdaQuery()
                .and(StringUtils.hasText(query.keyword()),
                        wrapper -> wrapper.like(SysTenant::getTenantName, query.keyword())
                                          .or()
                                          .like(SysTenant::getTenantCode, query.keyword()))
                .eq(query.status() != null, SysTenant::getStatus, query.status())
                .orderByDesc(SysTenant::getGmtCreate)
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(this::toVO);
    }

    @Override
    public java.util.List<Tenant.VO> visibleTenants() {
        // 平台身份（无租户上下文）：全部启用租户；租户用户：仅自身租户
        if (!TenantContextHolder.isPresent()) {
            return lambdaQuery().eq(SysTenant::getStatus, TenantConstants.STATUS_ENABLED)
                                .orderByAsc(SysTenant::getTenantName)
                                .list().stream().map(this::toVO).toList();
        }
        SysTenant self = getById(TenantContextHolder.get());
        return self == null ? java.util.List.of() : java.util.List.of(toVO(self));
    }

    @Override
    public Tenant.VO detail(String id) {
        SysTenant tenant = getById(id);
        if (tenant == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "租户不存在");
        }
        return toVO(tenant);
    }

    @Override
    public String create(Tenant.CreateRequest request) {
        SysTenant exists = lambdaQuery().eq(SysTenant::getTenantCode, request.tenantCode()).one();
        if (exists != null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "租户编码已存在");
        }
        String inviteCode = StringUtils.hasText(request.inviteCode())
                ? request.inviteCode().trim()
                : generateInviteCode();
        if (existsByInviteCode(inviteCode, null)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "邀请码已存在");
        }
        SysTenant tenant = SysTenant.builder()
                .tenantName(request.tenantName())
                .tenantCode(request.tenantCode())
                .contactPerson(request.contactPerson())
                .contactPhone(request.contactPhone())
                .status(request.status() == null ? TenantConstants.STATUS_ENABLED : request.status())
                .remark(request.remark())
                .inviteCode(inviteCode)
                .build();
        save(tenant);
        // 初始化内置角色（TENANT_ADMIN / USER），菜单授权复制自默认租户
        sysRoleService.ensureTenantRoles(tenant.getId());
        return tenant.getId();
    }

    @Override
    public boolean update(String id, Tenant.UpdateRequest request) {
        SysTenant tenant = getById(id);
        if (tenant == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "租户不存在");
        }
        if (TenantConstants.DEFAULT_TENANT_ID.equals(id)
                && request.status() != null && request.status() != TenantConstants.STATUS_ENABLED) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "内置默认租户不允许停用");
        }
        if (StringUtils.hasText(request.tenantName())) {
            tenant.setTenantName(request.tenantName());
        }
        if (request.contactPerson() != null) {
            tenant.setContactPerson(request.contactPerson());
        }
        if (request.contactPhone() != null) {
            tenant.setContactPhone(request.contactPhone());
        }
        if (request.status() != null) {
            tenant.setStatus(request.status());
        }
        if (request.remark() != null) {
            tenant.setRemark(request.remark());
        }
        if (request.inviteCode() != null) {
            String code = request.inviteCode().trim();
            if (!code.isEmpty() && existsByInviteCode(code, id)) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "邀请码已被其他租户使用");
            }
            tenant.setInviteCode(code.isEmpty() ? null : code);
        }
        tenantNameCache.remove(id);
        return updateById(tenant);
    }

    @Override
    public boolean delete(String id) {
        if (TenantConstants.DEFAULT_TENANT_ID.equals(id)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "内置默认租户不允许删除");
        }
        return removeById(id);
    }

    @Override
    public SysTenant requireEnabled(String tenantId) {
        SysTenant tenant = getById(tenantId);
        if (tenant == null || tenant.getStatus() == null
                || tenant.getStatus() != TenantConstants.STATUS_ENABLED) {
            throw new CustomerExpection(ErrorCode.USER_DISABLED, "所属租户已停用");
        }
        return tenant;
    }

    @Override
    public boolean isEnabled(String tenantId) {
        if (!StringUtils.hasText(tenantId)) {
            return false;
        }
        SysTenant tenant = getById(tenantId);
        return tenant != null && tenant.getStatus() != null
               && tenant.getStatus() == TenantConstants.STATUS_ENABLED;
    }

    @Override
    public String getTenantName(String tenantId) {
        if (!StringUtils.hasText(tenantId)) {
            return null;
        }
        return tenantNameCache.computeIfAbsent(tenantId, key -> {
            SysTenant tenant = getById(key);
            return tenant == null ? null : tenant.getTenantName();
        });
    }

    @Override
    public SysTenant requireByInviteCode(String inviteCode) {
        if (!StringUtils.hasText(inviteCode)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "邀请码不能为空");
        }
        SysTenant tenant = lambdaQuery().eq(SysTenant::getInviteCode, inviteCode.trim()).one();
        if (tenant == null || tenant.getStatus() == null
                || tenant.getStatus() != TenantConstants.STATUS_ENABLED) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "邀请码无效或租户已停用");
        }
        return tenant;
    }

    @Override
    public Tenant.SettingVO setting(String tenantId) {
        if (!StringUtils.hasText(tenantId)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "当前账号无所属租户");
        }
        SysTenant tenant = getById(tenantId);
        if (tenant == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "租户不存在");
        }
        return new Tenant.SettingVO(
                tenant.getId(),
                tenant.getTenantName(),
                tenant.getTenantCode(),
                tenant.getInviteCode()
        );
    }

    @Override
    public boolean updateInviteCode(String tenantId, String inviteCode) {
        if (!StringUtils.hasText(tenantId)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "当前账号无所属租户");
        }
        SysTenant tenant = getById(tenantId);
        if (tenant == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "租户不存在");
        }
        String code = StringUtils.hasText(inviteCode) ? inviteCode.trim() : null;
        if (code != null && existsByInviteCode(code, tenantId)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "邀请码已被其他租户使用");
        }
        tenant.setInviteCode(code);
        return updateById(tenant);
    }

    private boolean existsByInviteCode(String inviteCode, String excludeTenantId) {
        SysTenant one = lambdaQuery().eq(SysTenant::getInviteCode, inviteCode).one();
        return one != null && !Objects.equals(one.getId(), excludeTenantId);
    }

    private String generateInviteCode() {
        return "INV-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private Tenant.VO toVO(SysTenant tenant) {
        return new Tenant.VO(
                tenant.getId(),
                tenant.getTenantName(),
                tenant.getTenantCode(),
                tenant.getContactPerson(),
                tenant.getContactPhone(),
                tenant.getInviteCode(),
                tenant.getStatus(),
                tenant.getRemark(),
                tenant.getGmtCreate(),
                tenant.getGmtModified()
        );
    }
}
