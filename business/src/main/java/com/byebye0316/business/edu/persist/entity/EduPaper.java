package com.byebye0316.business.edu.persist.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 试卷信息表 */
@Data
public class EduPaper {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    private String tenantId;

    private String title;

    private String fileName;

    private String sourceUrl;

    private String sourceText;

    private Integer questionCount;

    private BigDecimal totalScore;

    /** 0解析中，1解析完成，2解析失败 */
    private Integer status;

    private String errorMessage;

    private String createUserId;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
