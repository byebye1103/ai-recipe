package com.byebye0316.business.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ai_config 表相关的 DTO / VO 聚合。
 */
public class AiConfigDto {

    public record CreateRequest(
            @NotBlank(message = "配置编码不能为空") String configCode,
            @NotBlank(message = "配置名称不能为空") String configName,
            @NotBlank(message = "供应商编码不能为空") String providerCode,
            @NotNull(message = "模型类型不能为空") Integer modelType,
            @NotBlank(message = "模型名称不能为空") String modelName,
            String baseUrl,
            String apiKeyCiphertext,
            String apiKeyLast4,
            BigDecimal temperature,
            BigDecimal topP,
            Integer maxTokens,
            Integer timeoutSeconds,
            Object extraConfig,
            String remark,
            @Schema(defaultValue = "0") Integer isDefault,
            @Schema(defaultValue = "1") Integer status
    ) {
    }

    public record UpdateRequest(
            String configName,
            String providerCode,
            Integer modelType,
            String modelName,
            String baseUrl,
            String apiKeyCiphertext,
            String apiKeyLast4,
            BigDecimal temperature,
            BigDecimal topP,
            Integer maxTokens,
            Integer timeoutSeconds,
            Object extraConfig,
            String remark,
            Integer isDefault,
            Integer status
    ) {
    }

    /** userId 为空时查询全部用户的配置（管理台视角）。 */
    public record Query(String userId, String configName, Integer modelType, Integer status) {
    }

    /** 不返回 apiKeyCiphertext。 */
    public record VO(
            String id,
            String userId,
            String configCode,
            String configName,
            String providerCode,
            Integer modelType,
            String modelName,
            @Schema(nullable = true) String baseUrl,
            @Schema(nullable = true) String apiKeyLast4,
            BigDecimal temperature,
            BigDecimal topP,
            @Schema(nullable = true) Integer maxTokens,
            Integer timeoutSeconds,
            @Schema(nullable = true) Object extraConfig,
            @Schema(nullable = true) String remark,
            Integer isDefault,
            Integer status,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }
}
