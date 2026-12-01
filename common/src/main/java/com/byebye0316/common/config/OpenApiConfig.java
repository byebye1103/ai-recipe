package com.byebye0316.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / springdoc 的全局 OpenAPI 元信息与 JWT 鉴权方案。
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "SaaS API",
                version = "v1",
                description = "SaaS 服务接口文档"
        ),
        security = @SecurityRequirement(name = "BearerAuth")
)
@SecurityScheme(
        name = "BearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "在 Authorization 头中传入：Bearer <token>"
)
public class OpenApiConfig {
}
