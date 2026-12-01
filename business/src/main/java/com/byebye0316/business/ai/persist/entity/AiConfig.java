package com.byebye0316.business.ai.persist.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/**
 * AI模型配置表
 * @TableName ai_config
 */
@Data
public class AiConfig {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 所属用户ID
     */
    private String userId;

    /**
     * 配置唯一编码
     */
    private String configCode;

    /**
     * 配置名称
     */
    private String configName;

    /**
     * 供应商编码
     */
    private String providerCode;

    /**
     * 模型类型：1对话，2向量，3重排，4图片
     */
    private Integer modelType;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * API地址
     */
    private String baseUrl;

    /**
     * 加密后的API密钥
     */
    private String apiKeyCiphertext;

    /**
     * 密钥末四位，用于脱敏展示
     */
    private String apiKeyLast4;

    /**
     * 温度参数
     */
    private BigDecimal temperature;

    /**
     * 核采样参数
     */
    private BigDecimal topP;

    /**
     * 最大生成Token数
     */
    private Integer maxTokens;

    /**
     * 请求超时时间（秒）
     */
    private Integer timeoutSeconds;

    /**
     * 供应商扩展参数
     */
    private Object extraConfig;

    /**
     * 配置备注
     */
    private String remark;

    /**
     * 是否默认配置：0否，1是
     */
    private Integer isDefault;

    /**
     * 状态：0禁用，1启用
     */
    private Integer status;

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