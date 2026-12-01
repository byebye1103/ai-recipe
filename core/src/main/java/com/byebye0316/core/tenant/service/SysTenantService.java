package com.byebye0316.core.tenant.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.tenant.dto.Tenant;
import com.byebye0316.core.tenant.entity.SysTenant;

public interface SysTenantService {

    /** 租户分页（平台超管使用）。 */
    IPage<Tenant.VO> page(PageRequest page, Tenant.Query query);

    /** 当前用户可见租户：平台超管全部启用租户，租户用户仅自身（用户页左侧租户树）。 */
    java.util.List<Tenant.VO> visibleTenants();

    /** 租户详情。 */
    Tenant.VO detail(String id);

    /** 新建租户，返回租户 id。 */
    String create(Tenant.CreateRequest request);

    /** 修改租户。 */
    boolean update(String id, Tenant.UpdateRequest request);

    /** 删除租户（逻辑删除；内置默认租户不可删）。 */
    boolean delete(String id);

    /** 查询启用中的租户实体，不存在或停用时抛业务异常。 */
    SysTenant requireEnabled(String tenantId);

    /** 租户是否存在且启用（认证过滤器高频调用，不抛异常）。 */
    boolean isEnabled(String tenantId);

    /** 租户名称，不存在返回 null。 */
    String getTenantName(String tenantId);

    /** 按邀请码查启用租户，无效抛业务异常。 */
    SysTenant requireByInviteCode(String inviteCode);

    /** 读取本租户设置（含邀请码）。 */
    Tenant.SettingVO setting(String tenantId);

    /** 维护本租户邀请码；传空表示清空。 */
    boolean updateInviteCode(String tenantId, String inviteCode);
}
