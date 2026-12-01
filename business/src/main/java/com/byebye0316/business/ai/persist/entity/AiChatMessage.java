package com.byebye0316.business.ai.persist.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

/**
 * AI消息记录表
 * @TableName ai_chat_message
 */
@Data
public class AiChatMessage {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 消息顺序
     */
    private Long seqNo;

    /**
     * 角色：1用户，2助手，3系统，4工具
     */
    private Integer roleType;

    /**
     * 类型：1文本，2多模态，3工具调用，4工具结果
     */
    private Integer messageType;

    /**
     * 消息文本内容
     */
    private String content;

    /**
     * 多模态或结构化消息内容
     */
    private Object contentJson;

    /**
     * 模型请求追踪ID
     */
    private String requestId;

    /**
     * 使用的模型配置ID
     */
    private String modelConfigId;

    /**
     * 实际使用的模型名称
     */
    private String modelName;

    /**
     * 状态：0生成中，1完成，2失败
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime gmtCreate;
}