package com.byebye0316.business.ai.persist.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/**
 * AI会话表
 * @TableName ai_chat_session
 */
@Data
public class AiChatSession {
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
     * 会话唯一编码
     */
    private String sessionCode;

    /**
     * 会话标题
     */
    private String title;

    /**
     * 业务类型：0普通对话
     */
    private Integer bizType;

    /**
     * 会话摘要，用于上下文记忆
     */
    private String summary;

    /**
     * AI图检查点状态（含消息历史，base64编码）
     */
    private String checkpointState;

    /**
     * 最后消息时间
     */
    private LocalDateTime lastMessageTime;

    /**
     * 状态：0关闭，1正常
     */
    private Integer status;

    /**
     * 逻辑删除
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