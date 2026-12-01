package com.byebye0316.core.quota.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Token 额度管理相关 DTO / VO 聚合。
 */
public class TokenQuota {

    /** 人员额度分页查询条件 */
    public record Query(
            @Schema(description = "租户ID，平台超管可指定；租户用户忽略") String tenantId,
            @Schema(description = "用户名/昵称关键词") String keyword
    ) {
    }

    /** 额度调整请求：delta 为增量（正数增加，负数扣减） */
    public record AdjustRequest(
            @NotNull(message = "用户ID不能为空") String userId,
            @NotNull(message = "额度变动值不能为空") Long delta,
            @Schema(description = "备注") String remark
    ) {
    }

    /** 人员额度列表行 */
    public record VO(
            String id,
            String userId,
            String username,
            @Schema(nullable = true) String nickname,
            @Schema(nullable = true) String tenantId,
            @Schema(nullable = true) String tenantName,
            Long totalQuota,
            Long availableQuota,
            Long usedQuota,
            LocalDateTime gmtModified
    ) {
    }

    /** 额度调整流水行 */
    public record LogVO(
            String id,
            String userId,
            String username,
            Integer changeType,
            Long changeAmount,
            Long beforeTotal,
            Long afterTotal,
            Long beforeAvailable,
            Long afterAvailable,
            @Schema(nullable = true) String operatorName,
            @Schema(nullable = true) String remark,
            LocalDateTime gmtCreate
    ) {
    }
}
