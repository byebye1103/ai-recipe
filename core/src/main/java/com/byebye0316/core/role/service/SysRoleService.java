package com.byebye0316.core.role.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.role.dto.Role;
import com.byebye0316.core.role.entity.SysRole;

import java.util.List;

public interface SysRoleService {

    /** 角色分页。 */
    IPage<Role.VO> page(PageRequest page, Role.Query query);

    /** 按租户查询角色（含已授权菜单ID），平台超管从租户维度管理角色授权时使用。 */
    java.util.List<Role.VO> listByTenant(String tenantId);

    /** 角色详情（含已授权菜单ID）。 */
    Role.VO detail(String id);

    /** 新建角色（含菜单授权），返回角色 id。 */
    String create(Role.CreateRequest request);

    /** 修改角色（menuIds 为 null 时不动授权）。 */
    boolean update(String id, Role.UpdateRequest request);

    /** 删除角色（内置 SUPER_ADMIN 不可删；级联解绑用户与菜单授权）。 */
    boolean delete(String id);

    /** 启用中的角色列表，供用户表单下拉。 */
    List<SysRole> listEnabled();

    /** 当前用户可分配的菜单：平台身份全部，租户用户为自身角色已授权菜单。 */
    List<com.byebye0316.core.menu.entity.AppMenu> assignableMenus();

    /** 角色绑定的用户ID列表。 */
    List<String> userIdsOfRole(String roleId);

    /** 重新绑定角色的用户集合（全量替换）。 */
    void assignUsers(String roleId, List<String> userIds);

    /** 用户拥有的角色ID列表。 */
    List<String> roleIdsOfUser(String userId);

    /** 用户拥有的角色编码列表。 */
    List<String> roleCodesOfUser(String userId);

    /** 用户的权限标识集合（授权菜单的 perms 非空并集）。 */
    List<String> permsOfUser(String userId);

    /** 用户可见菜单ID集合（其全部启用角色的授权并集）。 */
    List<String> menuIdsOfUser(String userId);

    /** 重新授权角色的菜单集合（全量替换）。 */
    void assignMenus(String roleId, List<String> menuIds);

    /** 保存用户角色绑定（全量替换；用户创建/编辑时调用，校验用户与角色租户一致）。 */
    void bindUserRoles(String userId, List<String> roleIds);

    /** 新建租户时初始化内置角色（TENANT_ADMIN、USER），菜单授权复制自默认租户同名角色。 */
    void ensureTenantRoles(String tenantId);

    /** 查询某租户下指定编码的角色，不存在返回 null。 */
    SysRole findByTenantAndCode(String tenantId, String roleCode);
}
