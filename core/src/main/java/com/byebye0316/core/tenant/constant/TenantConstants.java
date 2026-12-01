package com.byebye0316.core.tenant.constant;

/** 租户模块常量。 */
public final class TenantConstants {

    private TenantConstants() {
    }

    /** 内置默认租户：存量数据与新注册用户归属（见 V3__multi_tenant.sql）。 */
    public static final String DEFAULT_TENANT_ID = "00000000-0000-0000-0000-000000000001";

    /** 自助注册用户默认角色编码：保证新用户有可见菜单，避免登录后无路由可跳。 */
    public static final String DEFAULT_ROLE_CODE = "USER";

    /** 停用状态码（与 sys_tenant.status 一致）。 */
    public static final int STATUS_DISABLED = 0;

    /** 启用状态码。 */
    public static final int STATUS_ENABLED = 1;
}
