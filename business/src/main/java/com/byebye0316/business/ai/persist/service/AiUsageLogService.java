package com.byebye0316.business.ai.persist.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.business.ai.persist.entity.AiUsageLog;

/**
 * AI 调用记录内部服务：只供服务端对话流程调用，不暴露 CRUD 接口。
 */
public interface AiUsageLogService extends IService<AiUsageLog> {

    /**
     * 记录一次模型调用。
     */
    String recordUsage(
            String userId,
            String sessionId,
            String messageId,
            String requestId,
            String providerCode,
            String modelName,
            Integer callType,
            Long promptTokens,
            Long completionTokens,
            Long totalTokens,
            Long latencyMs,
            Integer status,
            String errorCode,
            String errorMessage
    );
}
