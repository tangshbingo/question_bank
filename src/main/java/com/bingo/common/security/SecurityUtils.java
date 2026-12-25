package com.bingo.common.security;

import com.bingo.common.error.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 从 Spring Security 上下文读取当前登录用户，避免控制器重复解析。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static AuthUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
            throw BusinessException.unauthorized("请先登录");
        }
        return user;
    }

    /** 获取当前登录用户；匿名访问公开接口时返回 null。 */
    public static AuthUser currentUserOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) return null;
        return user;
    }

    public static Long currentUserId() {
        return currentUser().id();
    }
}





