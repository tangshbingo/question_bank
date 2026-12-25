package com.bingo.security;

import com.bingo.config.AppProperties;
import com.bingo.security.impl.JwtServiceImpl;
import org.junit.jupiter.api.Test;
import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JwtServiceTest 测试类。
 *
 * @author tangsh
 * @since 2026-12-24
 */
class JwtServiceTest {
    private static final String SECRET = generateSecret();

    private static String generateSecret() {
        byte[] bytes = new byte[64];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void createsAndParsesSignedAccessToken() {
        JwtService service = new JwtServiceImpl(new AppProperties(
                new AppProperties.Jwt(SECRET, 30, 7),
                new AppProperties.Bootstrap(false, "admin", ""),
                new AppProperties.Study("Asia/Shanghai"), null, null));
        String token = service.createAccessToken(42L, "alice", "USER");
        JwtService.TokenClaims claims = service.parse(token);
        assertThat(claims.userId()).isEqualTo(42L);
        assertThat(claims.username()).isEqualTo("alice");
        assertThat(claims.role()).isEqualTo("USER");
        assertThat(service.accessTokenSeconds()).isEqualTo(1800);
    }
}




