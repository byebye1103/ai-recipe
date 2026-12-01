package com.byebye0316.core.role.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.tenant.constant.TenantConstants;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.role.dto.Role;
import com.byebye0316.core.menu.entity.AppMenu;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.core.role.entity.SysRole;
import com.byebye0316.core.role.entity.SysRoleMenu;
import com.byebye0316.core.role.entity.SysUserRole;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.menu.mapper.AppMenuMapper;
import com.byebye0316.core.user.mapper.AppUserMapper;
import com.byebye0316.core.role.mapper.SysRoleMapper;
import com.byebye0316.core.role.mapper.SysRoleMenuMapper;
import com.byebye0316.core.role.mapper.SysUserRoleMapper;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.common.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl
        extends ServiceImpl<SysRoleMapper, SysRole>
        implements SysRoleService {

    /** 平台超管角色编码：代码层直接放行全部菜单与权限。 */
    public static final String CODE_SUPER_ADMIN = "SUPER_ADMIN";
    /** 内置租户管理员角色编码：本租户用户/角色管理，可自定义角色与分配用户。 */
    public static final String CODE_TENANT_ADMIN = "TENANT_ADMIN";
    /** 内置超管角色ID（见 V4__rbac.sql 种子数据）。 */
    public static final String ID_SUPER_ADMIN = "10000000-0000-0000-0000-000000000001";

    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final AppMenuMapper appMenuMapper;
    /** 直接用 Mapper 查用户，避免与 AppUserServiceImpl 形成 Bean 循环依赖 */
    private final AppUserMapper appUserMapper;

    @Override
    public IPage<Role.VO> page(PageRequest page, Role.Query query) {
        IPage<SysRole> result = lambdaQuery()
                .and(StringUtils.hasText(query.keyword()),
                        wrapper -> wrapper.like(SysRole::getRoleName, query.keyword())
                                          .or()
                                          .like(SysRole::getRoleCode, query.keyword()))
                .eq(query.status() != null, SysRole::getStatus, query.status())
                .eq(StringUtils.hasText(query.tenantId()), SysRole::getTenantId, query.tenantId())
                .orderByAsc(SysRole::getSortNo)
                .orderByAsc(SysRole::getId)
                .page(new Page<>(page.currentPage(), page.pageSize()));
        Map<String, Long> userCounts = countUsersByRole(
                result.getRecords().stream().map(SysRole::getId).toList());
        return result.convert(role -> toVO(role, userCounts.getOrDefault(role.getId(), 0L)));
    }

    @Override
    public List<Role.VO> listByTenant(String tenantId) {
        // 仅平台身份（无租户上下文）可跨租户查询角色；租户用户禁止调用
        if (!StringUtils.hasText(tenantId) || TenantContextHolder.isPresent()) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "无操作权限");
        }
        List<SysRole> roles = lambdaQuery().eq(SysRole::getTenantId, tenantId)
                                           .orderByAsc(SysRole::getSortNo)
                                           .orderByAsc(SysRole::getId)
                                           .list();
        Map<String, Long> userCounts = countUsersByRole(roles.stream().map(SysRole::getId).toList());
        return roles.stream().map(role -> toVO(role, userCounts.getOrDefault(role.getId(), 0L))).toList();
    }

    @Override
    public Role.VO detail(String id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在");
        }
        return toVO(role, countUsersByRole(List.of(id)).getOrDefault(id, 0L));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(Role.CreateRequest request) {
        SysRole exists = lambdaQuery().eq(SysRole::getRoleCode, request.roleCode()).one();
        if (exists != null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色编码已存在");
        }
        SysRole role = SysRole.builder()
                .tenantId(TenantContextHolder.get())
                .roleName(request.roleName())
                .roleCode(request.roleCode().trim())
                .sortNo(request.sortNo() == null ? 0 : request.sortNo())
                .status(request.status() == null ? 1 : request.status())
                .remark(request.remark())
                .build();
        save(role);
        if (request.menuIds() != null) {
            replaceRoleMenus(role, request.menuIds());
        }
        return role.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(String id, Role.UpdateRequest request) {
        SysRole role = getById(id);
        if (role == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在");
        }
        if (CODE_SUPER_ADMIN.equals(role.getRoleCode())) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "内置超管角色不允许修改");
        }
        if (StringUtils.hasText(request.roleName())) {
            role.setRoleName(request.roleName());
        }
        if (request.sortNo() != null) {
            role.setSortNo(request.sortNo());
        }
        if (request.status() != null) {
            role.setStatus(request.status());
        }
        if (request.remark() != null) {
            role.setRemark(request.remark());
        }
        updateById(role);
        if (request.menuIds() != null) {
            replaceRoleMenus(role, request.menuIds());
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(String id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在");
        }
        if (CODE_SUPER_ADMIN.equals(role.getRoleCode()) || ID_SUPER_ADMIN.equals(id)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "内置超管角色不允许删除");
        }
        sysUserRoleMapper.delete(where(SysUserRole::getRoleId, id));
        sysRoleMenuMapper.delete(where(SysRoleMenu::getRoleId, id));
        return removeById(id);
    }

    @Override
    public List<SysRole> listEnabled() {
        return lambdaQuery().eq(SysRole::getStatus, 1)
                            .orderByAsc(SysRole::getSortNo)
                            .list();
    }

    @Override
    public List<String> userIdsOfRole(String roleId) {
        return sysUserRoleMapper.selectList(where(SysUserRole::getRoleId, roleId))
                                .stream().map(SysUserRole::getUserId).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignUsers(String roleId, List<String> userIds) {
        SysRole role = getById(roleId);
        if (role == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在");
        }
        // 租户管理员只能把本租户用户绑到本租户角色
        if (TenantContextHolder.isPresent()) {
            for (String userId : userIds) {
                var user = appUserMapper.selectById(userId);
                if (user == null || !TenantContextHolder.get().equals(user.getTenantId())) {
                    throw new CustomerExpection(ErrorCode.PARAM_ERROR, "存在不属于当前租户的用户");
                }
            }
        }
        sysUserRoleMapper.delete(where(SysUserRole::getRoleId, roleId));
        for (String userId : new LinkedHashSet<>(userIds)) {
            SysUserRole binding = SysUserRole.builder()
                    .tenantId(role.getTenantId())
                    .userId(userId)
                    .roleId(roleId)
                    .build();
            sysUserRoleMapper.insert(binding);
        }
    }

    @Override
    public List<String> roleIdsOfUser(String userId) {
        return sysUserRoleMapper.selectList(where(SysUserRole::getUserId, userId))
                                .stream().map(SysUserRole::getRoleId).toList();
    }

    @Override
    public List<String> roleCodesOfUser(String userId) {
        List<String> roleIds = roleIdsOfUser(userId);
        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        return listByIds(roleIds).stream()
                                 .filter(role -> Integer.valueOf(1).equals(role.getStatus()))
                                 .map(SysRole::getRoleCode)
                                 .toList();
    }

    @Override
    public List<String> menuIdsOfUser(String userId) {
        return menuIdsOfRoles(roleIdsOfUser(userId));
    }

    @Override
    public List<String> permsOfUser(String userId) {
        List<String> menuIds = menuIdsOfUser(userId);
        if (menuIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 授权菜单的 perms 非空并集（页面菜单与按钮菜单统一承载标识）
        return appMenuMapper.selectBatchIds(menuIds).stream()
                            .map(AppMenu::getPerms)
                            .filter(StringUtils::hasText)
                            .distinct()
                            .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(String roleId, List<String> menuIds) {
        SysRole role = getById(roleId);
        if (role == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在");
        }
        replaceRoleMenus(role, menuIds == null ? Collections.emptyList() : menuIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindUserRoles(String userId, List<String> roleIds) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "用户不存在：" + userId);
        }
        sysUserRoleMapper.delete(where(SysUserRole::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (String roleId : new LinkedHashSet<>(roleIds)) {
            SysRole role = getById(roleId);
            if (role == null) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在：" + roleId);
            }
            // 角色与用户必须属于同一租户，防止跨租户绑定
            if (!java.util.Objects.equals(role.getTenantId(), user.getTenantId())) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色与用户不属于同一租户");
            }
            SysUserRole binding = SysUserRole.builder()
                    .tenantId(role.getTenantId())
                    .userId(userId)
                    .roleId(roleId)
                    .build();
            sysUserRoleMapper.insert(binding);
        }
    }

    @Override
    public SysRole findByTenantAndCode(String tenantId, String roleCode) {
        return lambdaQuery().eq(SysRole::getTenantId, tenantId)
                            .eq(SysRole::getRoleCode, roleCode)
                            .one();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ensureTenantRoles(String tenantId) {
        // 复制默认租户的同名内置角色（含菜单授权），已存在则跳过（幂等）
        copyBuiltinRole(TenantConstants.DEFAULT_TENANT_ID, tenantId, TenantConstants.DEFAULT_ROLE_CODE);
        copyBuiltinRole(TenantConstants.DEFAULT_TENANT_ID, tenantId, CODE_TENANT_ADMIN);
    }

    /** 把源租户下指定编码角色连同菜单授权复制到目标租户。 */
    private void copyBuiltinRole(String sourceTenantId, String targetTenantId, String roleCode) {
        if (findByTenantAndCode(targetTenantId, roleCode) != null) {
            return;
        }
        SysRole source = lambdaQuery().eq(SysRole::getTenantId, sourceTenantId)
                                      .eq(SysRole::getRoleCode, roleCode)
                                      .one();
        if (source == null) {
            return;
        }
        SysRole copy = SysRole.builder()
                .tenantId(targetTenantId)
                .roleName(source.getRoleName())
                .roleCode(source.getRoleCode())
                .sortNo(source.getSortNo())
                .status(source.getStatus())
                .remark(source.getRemark())
                .build();
        save(copy);
        List<String> menuIds = sysRoleMenuMapper.selectList(where(SysRoleMenu::getRoleId, source.getId()))
                                                .stream().map(SysRoleMenu::getMenuId).toList();
        for (String menuId : new LinkedHashSet<>(menuIds)) {
            SysRoleMenu grant = SysRoleMenu.builder()
                    .tenantId(targetTenantId)
                    .roleId(copy.getId())
                    .menuId(menuId)
                    .build();
            sysRoleMenuMapper.insert(grant);
        }
    }

    private List<String> menuIdsOfRoles(List<String> roleIds) {
        return sysRoleMenuMapper.selectList(whereIn(SysRoleMenu::getRoleId, roleIds))
                                .stream().map(SysRoleMenu::getMenuId).distinct().toList();
    }

    @Override
    public List<AppMenu> assignableMenus() {
        List<AppMenu> all = appMenuMapper.selectList(
                new LambdaQueryWrapper<AppMenu>().eq(AppMenu::getStatus, 1)
                                                 .orderByAsc(AppMenu::getSortNo));
        // 平台身份（无租户上下文，含超管）可分配全部菜单
        if (!TenantContextHolder.isPresent() || SecurityUtil.hasRole(CODE_SUPER_ADMIN)) {
            return all;
        }
        // 租户用户仅可分配自身角色已授权的菜单（超管分配范围即上限）
        List<String> allowed = menuIdsOfUser(CurrentUser.getUserId());
        return all.stream().filter(menu -> allowed.contains(menu.getId())).toList();
    }

    private void replaceRoleMenus(SysRole role, List<String> menuIds) {
        List<String> target = menuIds == null ? Collections.emptyList() : menuIds;
        // 租户用户授权范围：不得超过自身角色已授权菜单；平台身份/超管不受限
        if (TenantContextHolder.isPresent() && !SecurityUtil.hasRole(CODE_SUPER_ADMIN)) {
            List<String> allowed = menuIdsOfUser(CurrentUser.getUserId());
            List<String> excess = target.stream().filter(id -> !allowed.contains(id)).distinct().toList();
            if (!excess.isEmpty()) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "存在超出可授权范围的菜单");
            }
        }
        sysRoleMenuMapper.delete(where(SysRoleMenu::getRoleId, role.getId()));
        for (String menuId : new LinkedHashSet<>(target)) {
            SysRoleMenu grant = SysRoleMenu.builder()
                    .tenantId(role.getTenantId())
                    .roleId(role.getId())
                    .menuId(menuId)
                    .build();
            sysRoleMenuMapper.insert(grant);
        }
    }

    private Map<String, Long> countUsersByRole(List<String> roleIds) {
        if (roleIds.isEmpty()) {
            return Map.of();
        }
        return sysUserRoleMapper.selectList(whereIn(SysUserRole::getRoleId, roleIds))
                                .stream()
                                .collect(Collectors.groupingBy(SysUserRole::getRoleId, Collectors.counting()));
    }

    private Role.VO toVO(SysRole role, Long userCount) {
        LambdaQueryWrapper<SysRoleMenu> eqWrapper = new LambdaQueryWrapper<>();
        eqWrapper.eq(SysRoleMenu::getRoleId, role.getId());
        List<String> menuIds = sysRoleMenuMapper.selectList(eqWrapper)
                .stream().map(SysRoleMenu::getMenuId).toList();
        return new Role.VO(
                role.getId(),
                role.getTenantId(),
                role.getRoleName(),
                role.getRoleCode(),
                role.getSortNo(),
                role.getStatus(),
                role.getRemark(),
                role.getGmtCreate(),
                role.getGmtModified(),
                menuIds,
                userCount
        );
    }

    /** eq 条件简写。 */
    private <T> LambdaQueryWrapper<T> where(SFunction<T, ?> column, Object value) {
        return new LambdaQueryWrapper<T>().eq(column, value);
    }

    /** in 条件简写，空集合直接返回空包装。 */
    private <T> LambdaQueryWrapper<T> whereIn(SFunction<T, ?> column, List<String> values) {
        LambdaQueryWrapper<T> wrapper = new LambdaQueryWrapper<>();
        if (values.isEmpty()) {
            wrapper.apply("1 = 0");
        } else {
            wrapper.in(column, values);
        }
        return wrapper;
    }
}
