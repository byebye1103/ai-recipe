package com.byebye0316.business.edu.persist.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 试卷题目表：每道题独立入库 */
@Data
public class EduQuestion {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    private String tenantId;

    private String paperId;

    private Integer questionNo;

    private String section;

    private String questionType;

    private BigDecimal score;

    private String stem;

    private String optionsJson;

    private String answer;

    private String analysis;

    private String knowledgeJson;

    private String difficulty;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
