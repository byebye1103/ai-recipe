package com.byebye0316.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PageRequest(

        @Schema(defaultValue = "10") @NotNull(message = "每页数量不能为空") @Min(
                value = 1,
                message = "每页数量不能小于1"
        ) @Max(
                value = 64,
                message = "每页数量不能超过64"
        ) Long pageSize,

        @Schema(defaultValue = "1") @NotNull(message = "当前页码不能为空") @Positive(message = "当前页码必须大于0") Long currentPage

) {
}
