package com.byebye0316.business.receipt.persist.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜谱具体步骤表
 *
 * @TableName setup
 */
@Data
public class Setup {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 菜谱ID
     */
    private String receiptId;

    /**
     * 上一步ID
     */
    private String preId;

    /**
     * 步骤序号
     */
    private Integer stepNo;

    /**
     * 步骤标题
     */
    private String stepTitle;

    /**
     * 步骤详细内容
     */
    private String stepContent;

    /**
     * 步骤图片地址
     */
    private String imageUrl;

    /**
     * 该步骤预计耗时（秒）
     */
    private Integer durationSeconds;

    /**
     * 是否删除：0否，1是
     */
    @TableLogic
    private Integer isDeleted;

    /**
     * 创建时间
     */
    private LocalDateTime gmtCreate;

    /**
     * 修改时间
     */
    private LocalDateTime gmtModified;
}