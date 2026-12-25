package com.bingo.common.api;

import java.time.OffsetDateTime;

/**
 * 统一 REST 响应包装，所有业务接口通过 code/message/data 返回结果。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public record ApiResponse<T>(String code, String message, T data, OffsetDateTime timestamp) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>("OK", "success", data, OffsetDateTime.now());
    }

    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    public static ApiResponse<Void> error(String code, String message) {
        return new ApiResponse<>(code, message, null, OffsetDateTime.now());
    }
}




