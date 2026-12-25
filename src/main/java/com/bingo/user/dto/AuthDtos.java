package com.bingo.user.dto;

import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * 注册登录、令牌、个人资料和后台用户状态的数据传输对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class AuthDtos {
    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_]{4,30}$", message = "用户名需为4-30位字母、数字或下划线") String username,
            @NotBlank @Size(min = 8, max = 72) String password,
            @Size(max = 80) String nickname) {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record WechatLoginRequest(@NotBlank @Size(max = 128) String code) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record LogoutRequest(@NotBlank String refreshToken) {
    }

    public record TokenResponse(String accessToken, String refreshToken, long expiresIn, UserView user, boolean newUser) {
    }

    public record UserView(Long id, String username, String nickname, String email, String phone,
                           String avatarUrl, Role role, UserStatus status, OffsetDateTime createdAt) {
    }

    public record UpdateProfileRequest(@Size(max = 80) String nickname, @Size(max = 120) String email,
                                       @Size(max = 30) String phone, @Size(max = 500) String avatarUrl) {
    }

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 8, max = 72) String newPassword) {
    }

    public record UpdateUserStatusRequest(UserStatus status) {
    }
}