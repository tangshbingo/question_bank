package com.bingo.common.error;

/**
 * 统一业务错误码枚举，用于 API 响应中的 code 字段。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum ErrorCode {
    /** 请求参数或业务前置条件不合法。 */
    BAD_REQUEST,
    /** Bean Validation 或约束校验失败。 */
    VALIDATION_ERROR,
    /** 未登录、令牌无效或登录凭据错误。 */
    UNAUTHORIZED,
    /** 已登录但无权访问目标资源。 */
    FORBIDDEN,
    /** 请求的业务资源不存在。 */
    NOT_FOUND,
    /** 当前资源状态与操作冲突。 */
    CONFLICT,
    /** 请求过于频繁，需要稍后重试。 */
    TOO_MANY_REQUESTS,
    /** 微信登录 code 无效或已使用。 */
    WECHAT_CODE_INVALID,
    /** 微信身份服务暂时不可用。 */
    WECHAT_UNAVAILABLE,
    /** 当前请求方法不被接口支持。 */
    METHOD_NOT_ALLOWED,
    /** 请求的 Content-Type 不被接口支持。 */
    UNSUPPORTED_MEDIA_TYPE,
    /** 数据库、缓存或下游服务暂时不可用。 */
    SERVICE_UNAVAILABLE,
    /** 未预期的服务端异常。 */
    INTERNAL_ERROR
}
