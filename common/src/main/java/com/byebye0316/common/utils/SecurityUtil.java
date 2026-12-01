package com.byebye0316.common.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.Collections;

/**
 * 认证信息读取工具。
 */
public class SecurityUtil {

    private SecurityUtil() {
    }

    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public static boolean isAuthenticated() {
        Authentication authentication = getAuthentication();
        return authentication != null
               && authentication.isAuthenticated()
               && !"anonymousUser".equals(authentication.getPrincipal());
    }

    public static Collection<? extends GrantedAuthority> getAuthorities() {
        Authentication authentication = getAuthentication();
        return authentication == null ? Collections.emptyList() : authentication.getAuthorities();
    }

    public static boolean hasAuthority(String authority) {
        return getAuthorities().stream()
                               .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    public static boolean hasRole(String role) {
        return hasAuthority("ROLE_" + role);
    }

    /**
     * 校验权限标识，不满足抛业务异常。
     * SUPER_ADMIN 代码层全放行；其余用户须持有其中任一权限标识。
     * 平台/租户接口的身份边界由菜单下发与角色授权范围控制。
     */
    public static void requirePerms(String... perms) {
        if (hasRole("SUPER_ADMIN")) {
            return;
        }
        for (String perm : perms) {
            if (hasAuthority(perm)) {
                return;
            }
        }
        throw new com.byebye0316.common.exception.CustomerExpection(
                com.byebye0316.common.enums.ErrorCode.PARAM_ERROR, "无操作权限");
    }

    public static void clearContext() {
        SecurityContextHolder.clearContext();
    }
}
