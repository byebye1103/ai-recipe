package com.byebye0316.business.ai.persist.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.business.ai.persist.entity.AiChatMessage;

/**
 * AI 消息内部服务：只供服务端对话流程调用，不暴露 CRUD 接口。
 */
public interface AiChatMessageService extends IService<AiChatMessage> {

    /**
     * 获取会话下一条消息序号。
     * 调用方应保证同一会话串行写入，避免 uk_session_seq 冲突。
     */
    Long nextSeqNo(String sessionId);

    /**
     * 记录一条对话消息。
     */
    String recordMessage(
            String sessionId,
            String userId,
            Long seqNo,
            Integer roleType,
            String content,
            String requestId,
            String modelName,
            Integer status
    );
}
