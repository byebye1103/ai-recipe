package com.byebye0316.business.edu.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface EduPaperDto {

    @Schema(description = "试卷查询条件")
    record Query(
            String keyword,
            Integer status
    ) {
    }

    @Schema(description = "试卷列表项")
    record VO(
            String id,
            String title,
            String fileName,
            String sourceUrl,
            Integer questionCount,
            BigDecimal totalScore,
            Integer status,
            String errorMessage,
            LocalDateTime gmtCreate
    ) {
    }

    @Schema(description = "试卷详情（含题目）")
    record Detail(
            String id,
            String title,
            String fileName,
            String sourceUrl,
            String sourceText,
            Integer questionCount,
            BigDecimal totalScore,
            Integer status,
            String errorMessage,
            LocalDateTime gmtCreate,
            List<EduQuestionDto.VO> questions
    ) {
    }
}
