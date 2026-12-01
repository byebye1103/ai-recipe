package com.byebye0316.core.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * sys_notification 表相关的 DTO / VO 聚合。
 */
public class Notification {

    public record Query(
            @Schema(description = "已读过滤：0未读，1已读，空为全部") Integer readFlag
    ) {
    }

    public record ReadRequest(
            @NotNull(message = "通知ID不能为空") String id
    ) {
    }

    public record VO(
            String id,
            String title,
            @Schema(nullable = true) String content,
            String notifyType,
            @Schema(nullable = true) String bizType,
            @Schema(nullable = true) String bizId,
            Integer readFlag,
            @Schema(nullable = true) LocalDateTime readTime,
            LocalDateTime gmtCreate
    ) {
    }
}
