package com.byebye0316.business.receipt.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * app_receipt 表相关的 DTO / VO 聚合。
 */
public class AppReceiptDto {

    /**
     * 新增时的嵌套步骤节点：children 指向下一步骤，步骤数量由前端嵌套层级决定。
     * 结构：{ 步骤一信息, children: { 步骤二信息, children: ... } }
     */
    public record StepNode(
            Integer stepNo,
            String stepTitle,
            @NotBlank(message = "步骤内容不能为空") String stepContent,
            String imageUrl,
            Integer durationSeconds,
            @Valid StepNode children
    ) {
    }

    public record CreateRequest(
            @NotBlank(message = "菜谱名称不能为空") String title,
            String description,
            String coverUrl,
            String category,
            @Schema(defaultValue = "1") @Min(value = 1, message = "难度需在 1-3 之间") @Max(value = 3, message = "难度需在 1-3 之间") Integer difficulty,
            @Schema(defaultValue = "1") @Min(value = 1, message = "适用人数不能小于 1") Integer servings,
            Integer prepTimeMinutes,
            Integer cookTimeMinutes,
            String tips,
            @Valid StepNode children
    ) {
    }

    public record UpdateRequest(
            String title,
            String description,
            String coverUrl,
            String category,
            Integer difficulty,
            Integer servings,
            Integer prepTimeMinutes,
            Integer cookTimeMinutes,
            String tips,
            Integer sourceType,
            Integer status,
            LocalDateTime publishTime,
            @Valid StepNode children
    ) {
    }

    /** userId 为空时查询全部用户的菜谱（管理台视角）。 */
    public record Query(String userId, String title, String category, Integer status) {
    }

    public record VO(
            String id,
            String userId,
            String title,
            @Schema(nullable = true) String description,
            @Schema(nullable = true) String coverUrl,
            @Schema(nullable = true) String category,
            Integer difficulty,
            Integer servings,
            @Schema(nullable = true) Integer prepTimeMinutes,
            @Schema(nullable = true) Integer cookTimeMinutes,
            @Schema(nullable = true) String tips,
            Integer sourceType,
            Integer status,
            @Schema(nullable = true) LocalDateTime publishTime,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }
}
