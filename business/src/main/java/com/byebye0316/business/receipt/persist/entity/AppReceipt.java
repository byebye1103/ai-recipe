package com.byebye0316.business.receipt.persist.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/**
 * 菜谱信息表
 * @TableName app_receipt
 */
@Data
public class AppReceipt {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 创建用户ID
     */
    private String userId;

    /**
     * 菜谱名称
     */
    private String title;

    /**
     * 菜谱描述
     */
    private String description;

    /**
     * 菜谱封面
     */
    private String coverUrl;

    /**
     * 菜谱分类
     */
    private String category;

    /**
     * 难度：1简单，2中等，3困难
     */
    private Integer difficulty;

    /**
     * 适用人数
     */
    private Integer servings;

    /**
     * 准备时间（分钟）
     */
    private Integer prepTimeMinutes;

    /**
     * 烹饪时间（分钟）
     */
    private Integer cookTimeMinutes;

    /**
     * 食材信息JSON
     */
    private Object ingredientsJson;

    /**
     * 烹饪提示
     */
    private String tips;

    /**
     * 来源：0用户创建，1AI生成
     */
    private Integer sourceType;

    /**
     * 状态：0草稿，1已发布，2已下架
     */
    private Integer status;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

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