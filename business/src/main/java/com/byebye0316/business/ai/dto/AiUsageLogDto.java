package com.byebye0316.business.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * ai_usage_log 表相关的 DTO / VO 聚合。
 */
public class AiUsageLogDto {

    public record CreateRequest(
            @NotNull(message = "用户ID不能为空") String userId,
            String sessionId,
            String messageId,
            String configId,
            @NotBlank(message = "请求追踪ID不能为空") String requestId,
            @NotBlank(message = "供应商编码不能为空") String providerCode,
            @NotBlank(message = "模型名称不能为空") String modelName,
            @Schema(defaultValue = "1") Integer callType,
            @Schema(defaultValue = "0") Long promptTokens,
            @Schema(defaultValue = "0") Long completionTokens,
            Long totalTokens,
            Long latencyMs,
            @Schema(defaultValue = "1") Integer status,
            String errorCode,
            String errorMessage
    ) {
    }

    public record UpdateRequest(
            Integer status,
            String errorCode,
            String errorMessage
    ) {
    }

    public record Query(String sessionId, String modelName, Integer status) {
    }

    public record VO(
            String id,
            String userId,
            @Schema(nullable = true) String sessionId,
            @Schema(nullable = true) String messageId,
            @Schema(nullable = true) String configId,
            String requestId,
            String providerCode,
            String modelName,
            Integer callType,
            Long promptTokens,
            Long completionTokens,
            Long totalTokens,
            @Schema(nullable = true) Long latencyMs,
            Integer status,
            @Schema(nullable = true) String errorCode,
            @Schema(nullable = true) String errorMessage,
            LocalDateTime gmtCreate
    ) {
    }
}
