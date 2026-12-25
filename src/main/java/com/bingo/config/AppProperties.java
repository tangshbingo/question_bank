package com.bingo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 绑定 application.yml 中 app.* 的类型安全配置。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Bootstrap bootstrap, Study study, Wechat wechat, Upload upload) {    public record Jwt(String secret, long accessTokenMinutes, long refreshTokenDays) {
    }

    public record Bootstrap(boolean enabled, String adminUsername, String adminPassword) {
    }

    public record Study(String zone) {
    }

    public record Wechat(String appId, String appSecret, Duration connectTimeout, Duration readTimeout) {
    }

    public record Upload(String avatarDirectory, String publicPrefix) {
    }
}