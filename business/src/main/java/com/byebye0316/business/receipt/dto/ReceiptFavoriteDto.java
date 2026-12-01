package com.byebye0316.business.receipt.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * receipt_favorite 表相关的 DTO / VO 聚合。
 */
public class ReceiptFavoriteDto {

    public record CreateRequest(@NotNull(message = "菜谱ID不能为空") String receiptId) {
    }

    public record UpdateRequest(@NotNull(message = "菜谱ID不能为空") String receiptId) {
    }

    /** userId 为空时查询全部用户的收藏（管理台视角）。 */
    public record Query(String userId, String receiptId) {
    }

    public record VO(String id, String userId, String receiptId, LocalDateTime gmtCreate) {
    }
}
