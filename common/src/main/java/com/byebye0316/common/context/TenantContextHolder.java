package com.byebye0316.common.context;

/**
 * 租户上下文：请求线程内的当前租户 ID。
 *
 * <p>由 JwtAuthenticationFilter 在认证后写入；MyBatis-Plus 租户拦截器读取它给 SQL 追加
 * tenant_id 过滤条件。上下文为空表示平台级访问（超管/匿名），拦截器跳过过滤。</p>
 *
 * <p>异步线程通过 TaskDecorator 传递（见 AsyncConfig），业务代码不要手动 set/clear。</p>
 */
public final class TenantContextHolder {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantContextHolder() {
    }

    public static void set(String tenantId) {
        CURRENT.set(tenantId);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static boolean isPresent() {
        return CURRENT.get() != null && !CURRENT.get().isBlank();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
