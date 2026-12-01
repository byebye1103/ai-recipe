package com.byebye0316.business.ai.persist.event;

/**
 * 对话落库事件。
 *
 * <p>对话接口只发布事件，不直接写会话、消息、调用记录，避免数据库写入阻塞 SSE 响应。</p>
 */
public record AiConversationPersistEvent(
        String userId,
        String sessionCode,
        String title,
        String requestId,
        String prompt,
        String completion,
        Long latencyMs,
        boolean success,
        String errorCode,
        String errorMessage,
        String modelName,
        String providerCode,
        Long promptTokens,
        Long completionTokens,
        Long totalTokens,
        boolean quotaSettled
) {
}
