package com.bingo.user.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 注册、密码登录、微信登录、刷新令牌和退出登录接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "认证接口", description = "用户注册、登录、令牌刷新和退出")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "用户注册并返回访问令牌与刷新令牌")
    @PostMapping("/register")
    public ApiResponse<AuthDtos.TokenResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @Operation(summary = "使用用户名和密码登录")
    @PostMapping("/login")
    public ApiResponse<AuthDtos.TokenResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @Operation(summary = "使用小程序 wx.login code 登录，首次自动注册")
    @PostMapping("/wechat/login")
    public ApiResponse<AuthDtos.TokenResponse> wechatLogin(@Valid @RequestBody AuthDtos.WechatLoginRequest request) {
        return ApiResponse.ok(authService.wechatLogin(request));
    }

    @Operation(summary = "使用刷新令牌换取新令牌")
    @PostMapping("/refresh")
    public ApiResponse<AuthDtos.TokenResponse> refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.refreshToken()));
    }

    @Operation(summary = "退出登录并删除刷新令牌")
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody AuthDtos.LogoutRequest request) {
        authService.logout(request.refreshToken());
        return ApiResponse.ok();
    }
}