package com.byebye0316.business.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

/**
 * ai_chat_session 表相关的 DTO / VO 聚合。
 */
public class AiChatSessionDto {

    public record CreateRequest(
            @NotBlank(message = "会话编码不能为空") String sessionCode,
            String title,
            @Schema(defaultValue = "0") Integer bizType,
            String summary
    ) {
    }

    public record UpdateRequest(
            String title,
            Integer bizType,
            String summary,
            Integer status
    ) {
    }

    public record Query(String title, Integer bizType, Integer status) {
    }

    public record VO(
            String id,
            String userId,
            String sessionCode,
            @Schema(nullable = true) String title,
            Integer bizType,
            @Schema(nullable = true) String summary,
            @Schema(nullable = true) LocalDateTime lastMessageTime,
            Integer status,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }
}
