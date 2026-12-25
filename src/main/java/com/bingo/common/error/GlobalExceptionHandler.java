package com.bingo.common.error;

import com.bingo.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * 全局异常处理器。
 * 将业务异常、请求参数异常、数据访问异常和系统异常统一转换为小程序可直接展示的 ApiResponse。
 * 4xx 使用稳定业务错误码和友好中文提示；5xx 不向客户端暴露 SQL、堆栈、类名或内部实现细节。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    /** 全局异常处理器日志对象，用于记录异常分类、请求路径和服务端堆栈。 */
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常：错误码和提示由业务层定义，可直接返回给小程序展示。 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
        return response(ex.getStatus(), ex.getCode(), ex.getMessage(), ex);
    }

    /** Bean Validation 校验失败，例如必填项为空、长度或格式不符合要求。 */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleBind(BindException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(this::fieldMessage)
                .distinct()
                .collect(Collectors.joining("；"));
        return response(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR,
                StringUtils.hasText(message) ? message : "请求参数校验失败，请检查后重试", ex);
    }

    /** 方法参数上的约束校验失败。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraint(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getMessage())
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.joining("；"));
        return response(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR,
                StringUtils.hasText(message) ? message : "请求参数校验失败，请检查后重试", ex);
    }

    /** Spring 6 方法级参数校验异常。 */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodValidation(HandlerMethodValidationException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR,
                "请求参数校验失败，请检查后重试", ex);
    }

    /** JSON 格式错误、字段类型错误或枚举值非法。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotReadable(HttpMessageNotReadableException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST,
                "请求内容格式不正确，请检查后重试", ex);
    }

    /** 缺少必填查询参数或表单参数。 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(MissingServletRequestParameterException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST,
                "缺少必填参数：" + ex.getParameterName(), ex);
    }

    /** 路径参数或查询参数类型不匹配。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST,
                "参数 " + ex.getName() + " 格式不正确", ex);
    }

    /** 上传请求缺少必要的文件字段。 */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingPart(MissingServletRequestPartException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "缺少上传文件", ex);
    }

    /** 上传文件超过配置大小。 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleUploadSize(MaxUploadSizeExceededException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR,
                "上传文件过大，请压缩后重试", ex);
    }

    /** 非法的 multipart 上传请求。 */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMultipart(MultipartException ex) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST,
                "上传请求格式不正确，请重新选择文件", ex);
    }

    /** 请求方式不被接口支持。 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return response(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED,
                "当前接口不支持该请求方式", ex);
    }

    /** Content-Type 不被接口支持。 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "请求内容类型不支持，请使用 application/json", ex);
    }

    /** 请求的接口或静态资源不存在。 */
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNotFound(Exception ex) {
        return response(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "请求的接口不存在", ex);
    }

    /** 登录认证失败或登录状态失效。 */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex) {
        return response(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "登录已失效，请重新登录", ex);
    }

    /** 已登录但没有访问权限。 */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleDenied(AccessDeniedException ex) {
        return response(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "无权访问该资源", ex);
    }

    /** 唯一键冲突、非空约束或其他数据完整性错误。 */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        return response(HttpStatus.CONFLICT, ErrorCode.CONFLICT,
                "数据已存在或当前操作与数据状态冲突", ex);
    }

    /** 乐观锁冲突，例如同一记录被其他请求同时修改。 */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLock(OptimisticLockingFailureException ex) {
        return response(HttpStatus.CONFLICT, ErrorCode.CONFLICT,
                "数据已被其他操作修改，请刷新后重试", ex);
    }

    /** 数据库行锁等待失败或并发写入冲突。 */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handlePessimisticLock(PessimisticLockingFailureException ex) {
        return response(HttpStatus.CONFLICT, ErrorCode.CONFLICT,
                "当前操作较为频繁，请稍后重试", ex);
    }

    /** 数据库连接池、Redis 等资源暂时不可用。 */
    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceFailure(DataAccessResourceFailureException ex) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE,
                "服务暂时不可用，请稍后重试", ex);
    }

    /** 调用其他 HTTP 服务失败。 */
    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ApiResponse<Void>> handleRestClient(RestClientException ex) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE,
                "外部服务暂时不可用，请稍后重试", ex);
    }

    /** 其他数据库访问异常，例如 SQL 执行失败。 */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataAccess(DataAccessException ex) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE,
                "服务暂时不可用，请稍后重试", ex);
    }

    /** 请求处理超时。 */
    @ExceptionHandler(TimeoutException.class)
    public ResponseEntity<ApiResponse<Void>> handleTimeout(TimeoutException ex) {
        return response(HttpStatus.GATEWAY_TIMEOUT, ErrorCode.SERVICE_UNAVAILABLE,
                "请求处理超时，请稍后重试", ex);
    }

    /** 兜底异常：只向客户端返回通用提示，完整堆栈仅写入服务端日志。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception ex) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                "服务开小差了，请稍后重试", ex);
    }

    /**
     * 统一记录错误日志并构造客户端响应。
     * 所有报错统一记录 ERROR；5xx 额外打印完整异常堆栈。日志不记录请求体和敏感信息。
     */
    private ResponseEntity<ApiResponse<Void>> response(HttpStatus status, ErrorCode code, String message, Throwable ex) {
        HttpServletRequest request = currentRequest();
        String method = request == null ? "-" : request.getMethod();
        String path = request == null ? "-" : request.getRequestURI();
        String exceptionName = ex == null ? "-" : ex.getClass().getSimpleName();

        // 所有请求报错统一使用 ERROR 级别，便于日志平台按同一级别检索。
        log.error("Request failed method={} path={} status={} code={} exception={} reason={} rootCause={}",
                method, path, status.value(), code.name(), exceptionName, message,
                status.is5xxServerError() && ex != null ? rootMessage(ex) : "-");
        if (status.is5xxServerError() && ex != null && !(ex instanceof BusinessException)) {
            log.error("Request exception stack trace", ex);
        }
        return ResponseEntity.status(status).body(ApiResponse.error(code.name(), message));
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private String fieldMessage(FieldError error) {
        String message = StringUtils.hasText(error.getDefaultMessage()) ? error.getDefaultMessage() : "格式不正确";
        return "参数 " + error.getField() + "：" + message;
    }

    private String rootMessage(Throwable ex) {
        Throwable cursor = ex;
        while (cursor.getCause() != null && cursor.getCause() != cursor) {
            cursor = cursor.getCause();
        }
        return cursor.getMessage() == null ? ex.getClass().getSimpleName() : cursor.getMessage();
    }
}

