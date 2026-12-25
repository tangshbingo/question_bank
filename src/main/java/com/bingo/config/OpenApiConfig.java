package com.bingo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 配置 Swagger UI 使用的 JWT Bearer 认证方案。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI questionBankOpenApi() {
        String scheme = "bearerAuth";
        return new OpenAPI()
                .info(new Info().title("question_bank API").version("1.0.0")
                        .description("答题、练习、考试与学习统计后端接口"))
                .addSecurityItem(new SecurityRequirement().addList(scheme))
                .components(new Components().addSecuritySchemes(scheme,
                        new SecurityScheme().name(scheme).type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")));
    }
}




