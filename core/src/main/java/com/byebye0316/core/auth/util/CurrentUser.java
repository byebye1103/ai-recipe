package com.byebye0316.core.auth.util;

import com.byebye0316.core.user.entity.AppUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class CurrentUser {

    private CurrentUser() {
    }

    public static AppUser get() {

        Authentication authentication = SecurityContextHolder.getContext()
                                                             .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof AppUser)) {
            throw new AccessDeniedException("用户未登录");
        }

        return (AppUser) authentication.getPrincipal();
    }

    public static String getUserId() {
        return get().getId();
    }


    public static String getUsername() {
        return get().getUsername();
    }
}