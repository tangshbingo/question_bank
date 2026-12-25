package com.bingo.security;

/**
 * JWT 访问令牌业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface JwtService {
    String createAccessToken(Long userId, String username, String role);

    TokenClaims parse(String token);

    long accessTokenSeconds();

    /** JWT 中携带的用户身份信息。 */
    record TokenClaims(Long userId, String username, String role) {
    }
}
