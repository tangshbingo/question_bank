package com.bingo.user.service;

import com.bingo.user.dto.AuthDtos;

/**
 * 用户认证业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface AuthService {
    AuthDtos.TokenResponse register(AuthDtos.RegisterRequest request);

    AuthDtos.TokenResponse login(AuthDtos.LoginRequest request);

    AuthDtos.TokenResponse wechatLogin(AuthDtos.WechatLoginRequest request);

    AuthDtos.TokenResponse refresh(String refreshToken);

    void logout(String refreshToken);
}
