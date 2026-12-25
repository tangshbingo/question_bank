package com.bingo.security;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.error.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 以统一 JSON 格式返回未登录和无权限错误。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Component
public class RestAuthHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {
    /** 安全认证异常日志，所有认证和授权错误统一按 ERROR 级别记录。 */
    private static final Logger log = LoggerFactory.getLogger(RestAuthHandlers.class);
    private final ObjectMapper objectMapper;

    public RestAuthHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        log.error("Request failed method={} path={} status=401 code={} exception={} reason={}",
                request.getMethod(), request.getRequestURI(), ErrorCode.UNAUTHORIZED.name(),
                ex.getClass().getSimpleName(), "请先登录");
        write(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.UNAUTHORIZED.name(), "请先登录");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        log.error("Request failed method={} path={} status=403 code={} exception={} reason={}",
                request.getMethod(), request.getRequestURI(), ErrorCode.FORBIDDEN.name(),
                ex.getClass().getSimpleName(), "无权访问该资源");
        write(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.FORBIDDEN.name(), "无权访问该资源");
    }

    private void write(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(code, message));
    }
}






