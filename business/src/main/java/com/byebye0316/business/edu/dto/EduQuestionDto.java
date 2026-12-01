package com.byebye0316.business.edu.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

public interface EduQuestionDto {

    record Option(
            String key,
            String text
    ) {
    }

    @Schema(description = "试卷题目")
    record VO(
            String id,
            Integer questionNo,
            String section,
            String questionType,
            BigDecimal score,
            String stem,
            List<Option> options,
            String answer,
            String analysis,
            List<String> knowledgePoints,
            String difficulty
    ) {
    }
}
