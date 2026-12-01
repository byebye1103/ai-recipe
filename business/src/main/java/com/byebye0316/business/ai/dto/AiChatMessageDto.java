package com.byebye0316.business.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * ai_chat_message 表相关的 DTO / VO 聚合。
 */
public class AiChatMessageDto {

    public record CreateRequest(
            @NotNull(message = "会话ID不能为空") String sessionId,
            @NotNull(message = "用户ID不能为空") String userId,
            @NotNull(message = "消息顺序不能为空") Long seqNo,
            @NotNull(message = "角色类型不能为空") Integer roleType,
            @Schema(defaultValue = "1") Integer messageType,
            String content,
            Object contentJson,
            String requestId,
            String modelConfigId,
            String modelName,
            @Schema(defaultValue = "1") Integer status
    ) {
    }

    public record UpdateRequest(
            String content,
            Object contentJson,
            Integer status
    ) {
    }

    public record Query(String sessionId, Integer roleType, Integer status) {
    }

    public record VO(
            String id,
            String sessionId,
            String userId,
            Long seqNo,
            Integer roleType,
            Integer messageType,
            @Schema(nullable = true) String content,
            @Schema(nullable = true) Object contentJson,
            @Schema(nullable = true) String requestId,
            @Schema(nullable = true) String modelConfigId,
            @Schema(nullable = true) String modelName,
            Integer status,
            LocalDateTime gmtCreate
    ) {
    }
}
