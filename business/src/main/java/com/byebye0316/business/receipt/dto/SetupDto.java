package com.byebye0316.business.receipt.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * setup 表相关的 DTO / VO 聚合。
 */
public class SetupDto {

    public record CreateRequest(
            @NotNull(message = "菜谱ID不能为空") String receiptId,
            String preId,
            @NotNull(message = "步骤序号不能为空") Integer stepNo,
            String stepTitle,
            @NotBlank(message = "步骤内容不能为空") String stepContent,
            String imageUrl,
            Integer durationSeconds
    ) {
    }

    public record UpdateRequest(
            String preId,
            Integer stepNo,
            String stepTitle,
            String stepContent,
            String imageUrl,
            Integer durationSeconds
    ) {
    }

    public record Query(String receiptId) {
    }

    public record VO(
            String id,
            String receiptId,
            @Schema(nullable = true) String preId,
            Integer stepNo,
            @Schema(nullable = true) String stepTitle,
            String stepContent,
            @Schema(nullable = true) String imageUrl,
            @Schema(nullable = true) Integer durationSeconds,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }
}
