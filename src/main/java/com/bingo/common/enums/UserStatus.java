package com.bingo.common.enums;

/**
 * 用户账号状态：正常或停用。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum UserStatus {
    /**
     * 正常：允许登录和访问受保护接口。
     */
    ACTIVE,
    /**
     * 停用：禁止登录和刷新令牌。
     */
    DISABLED
}


