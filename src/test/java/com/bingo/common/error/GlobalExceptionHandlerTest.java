package com.bingo.common.error;

import com.bingo.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var objectMapper = Jackson2ObjectMapperBuilder.json().build();
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void returnsBusinessErrorAsFriendlyMessage() throws Exception {
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    @Test
    void returnsValidationErrorForInvalidBody() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("参数 username：用户名不能为空"));
    }

    @Test
    void returnsBadRequestForMalformedJson() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求内容格式不正确，请检查后重试"));
    }

    @Test
    void returnsBadRequestForMissingOrInvalidParameters() throws Exception {
        mockMvc.perform(get("/test/missing"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("缺少必填参数：name"));

        mockMvc.perform(get("/test/type/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("参数 id 格式不正确"));
    }

    @Test
    void returnsConflictForDataIntegrityFailure() throws Exception {
        mockMvc.perform(get("/test/integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("数据已存在或当前操作与数据状态冲突"));
    }

    @Test
    void returnsServiceUnavailableForResourceFailure() throws Exception {
        mockMvc.perform(get("/test/resource"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("服务暂时不可用，请稍后重试"));
    }

    @Test
    void returnsMethodAndMediaTypeErrors() throws Exception {
        mockMvc.perform(post("/test/method"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("username=test"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void returnsAuthenticationAndAuthorizationErrors() throws Exception {
        mockMvc.perform(get("/test/authentication"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("登录已失效，请重新登录"));

        mockMvc.perform(get("/test/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("无权访问该资源"));
    }

    @Test
    void hidesInternalDetailsForUnknownException() throws Exception {
        mockMvc.perform(get("/test/unknown"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("服务开小差了，请稍后重试"));
    }

    @RestController
    @RequestMapping("/test")
    static class TestController {
        @GetMapping("/business")
        public ApiResponse<Void> business() {
            throw BusinessException.conflict("用户名已存在");
        }

        @PostMapping("/validate")
        public ApiResponse<Void> validate(@Valid @RequestBody TestRequest request) {
            return ApiResponse.ok();
        }

        @GetMapping("/missing")
        public ApiResponse<Void> missing(@RequestParam String name) {
            return ApiResponse.ok();
        }

        @GetMapping("/type/{id}")
        public ApiResponse<Void> type(@PathVariable Long id) {
            return ApiResponse.ok();
        }

        @GetMapping("/integrity")
        public ApiResponse<Void> integrity() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint");
        }

        @GetMapping("/resource")
        public ApiResponse<Void> resource() {
            throw new DataAccessResourceFailureException("connection refused");
        }

        @GetMapping("/method")
        public ApiResponse<Void> method() {
            return ApiResponse.ok();
        }

        @GetMapping("/authentication")
        public ApiResponse<Void> authentication() {
            throw new BadCredentialsException("bad credentials");
        }

        @GetMapping("/denied")
        public ApiResponse<Void> denied() {
            throw new AccessDeniedException("denied");
        }

        @GetMapping("/unknown")
        public ApiResponse<Void> unknown() {
            throw new IllegalStateException("database password=secret");
        }
    }

    record TestRequest(@NotBlank(message = "用户名不能为空") String username) {
    }
}
