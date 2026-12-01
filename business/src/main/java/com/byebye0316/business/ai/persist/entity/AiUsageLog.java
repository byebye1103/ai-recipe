package com.byebye0316.business.ai.persist.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

/**
 * AI模型调用记录表
 * @TableName ai_usage_log
 */
@Data
public class AiUsageLog {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 关联消息ID
     */
    private String messageId;

    /**
     * 模型配置ID
     */
    private String configId;

    /**
     * 模型调用追踪ID
     */
    private String requestId;

    /**
     * 供应商编码
     */
    private String providerCode;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * 调用类型：1对话，2向量，3重排，4图片
     */
    private Integer callType;

    /**
     * 输入Token数
     */
    private Long promptTokens;

    /**
     * 输出Token数
     */
    private Long completionTokens;

    /**
     * 总Token数
     */
    private Long totalTokens;

    /**
     * 调用耗时（毫秒）
     */
    private Long latencyMs;

    /**
     * 调用状态：0失败，1成功
     */
    private Integer status;

    /**
     * 错误编码
     */
    private String errorCode;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 调用时间
     */
    private LocalDateTime gmtCreate;
}