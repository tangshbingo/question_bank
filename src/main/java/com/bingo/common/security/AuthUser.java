package com.bingo.common.security;

/**
 * 认证成功后放入 SecurityContext 的轻量当前用户信息。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public record AuthUser(Long id, String username, String role) {
}




