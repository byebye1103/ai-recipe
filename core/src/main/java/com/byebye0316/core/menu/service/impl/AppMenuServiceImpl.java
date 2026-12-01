package com.byebye0316.core.menu.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.core.menu.entity.AppMenu;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.menu.mapper.AppMenuMapper;
import com.byebye0316.core.menu.service.AppMenuService;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.core.role.service.impl.SysRoleServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AppMenuServiceImpl
        extends ServiceImpl<AppMenuMapper, AppMenu>
        implements AppMenuService {

    private final SysRoleService sysRoleService;

    /** 租户专属菜单：依赖租户上下文，平台用户（无租户）不可见，避免访问时报「租户不存在」。 */
    private static final Set<String> TENANT_SCOPED_COMPONENTS =
            Set.of("views/System/TenantSetting/index.vue");

    @Override
    public List<AppMenu> nav() {
        // 隐藏菜单（visible=0）同样下发：它们是新增/编辑/详情等独立页面的路由来源。
        // 侧边栏按 visible 过滤，路由层按 component 注册，两者互不干扰。
        List<AppMenu> all = lambdaQuery().eq(AppMenu::getStatus, 1)
                                         .orderByAsc(AppMenu::getSortNo)
                                         .orderByAsc(AppMenu::getId)
                                         .list();
        // RBAC：平台用户与超管角色全量可见；其余用户按角色授权过滤
        if (!TenantContextHolder.isPresent()) {
            return all.stream().filter(menu -> !isTenantScoped(menu)).toList();
        }
        List<String> roleCodes = sysRoleService.roleCodesOfUser(CurrentUser.getUserId());
        if (roleCodes.contains(SysRoleServiceImpl.CODE_SUPER_ADMIN)) {
            return all;
        }
        List<String> menuIds = sysRoleService.menuIdsOfUser(CurrentUser.getUserId());
        return all.stream()
                  .filter(menu -> menuIds.contains(menu.getId()))
                  .toList();
    }

    private boolean isTenantScoped(AppMenu menu) {
        return menu.getComponent() != null && TENANT_SCOPED_COMPONENTS.contains(menu.getComponent());
    }

    @Override
    public List<AppMenu> all() {

        return lambdaQuery().orderByAsc(AppMenu::getSortNo)
                            .orderByAsc(AppMenu::getId)
                            .list();
    }

    @Override
    public AppMenu create(
            String name,
            String path,
            String icon,
            String component,
            String menuType,
            String perms,
            String parentId,
            Integer sortNo,
            Integer visible,
            Integer status,
            String routeMeta) {
        AppMenu entity = AppMenu.builder()
                .name(name)
                .path(path)
                .component(component)
                .parentId(parentId)
                .icon(icon)
                .menuType(menuType)
                .perms(perms)
                .sortNo(sortNo)
                .visible(visible)
                .status(status)
                .routeMeta(routeMeta)
                .build();
        save(entity);
        return entity;
    }

    @Override
    public AppMenu update(
            String id,
            String name,
            String path,
            String icon,
            String component,
            String menuType,
            String perms,
            String parentId,
            Integer sortNo,
            Integer visible,
            Integer status,
            String routeMeta) {
        AppMenu entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(
                    ErrorCode.PARAM_ERROR,
                    "菜单不存在"
            );
        }
        entity.setName(name);
        entity.setPath(path);
        entity.setComponent(component);
        // 空值语义：更新保留原值
        if (parentId != null) entity.setParentId(parentId);
        if (icon != null) entity.setIcon(icon);
        if (menuType != null) entity.setMenuType(menuType);
        if (perms != null) entity.setPerms(perms);
        if (sortNo != null) entity.setSortNo(sortNo);
        if (visible != null) entity.setVisible(visible);
        if (status != null) entity.setStatus(status);
        if (routeMeta != null) entity.setRouteMeta(routeMeta);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean removeMenu(String id) {
        return removeById(id);
    }
}
