package com.bingo.security.impl;

import com.bingo.security.JwtService;

import com.bingo.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * 签发和校验短期 JWT 访问令牌。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class JwtServiceImpl implements JwtService {
    private final SecretKey key;
    private final long accessMinutes;

    public JwtServiceImpl(AppProperties properties) {
        byte[] bytes = Decoders.BASE64.decode(properties.jwt().secret());
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret must decode to at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessMinutes = properties.jwt().accessTokenMinutes();
    }

    @Override

    public String createAccessToken(Long userId, String username, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("username", username)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    @Override

    public TokenClaims parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new TokenClaims(Long.valueOf(claims.getSubject()),
                claims.get("username", String.class), claims.get("role", String.class));
    }

    @Override

    public long accessTokenSeconds() {
        return accessMinutes * 60;
    }
}







