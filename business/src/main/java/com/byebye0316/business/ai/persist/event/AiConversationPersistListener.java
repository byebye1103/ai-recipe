package com.byebye0316.business.ai.persist.event;

import com.byebye0316.business.ai.persist.event.AiConversationPersistEvent;
import com.byebye0316.business.ai.persist.service.AiChatMessageService;
import com.byebye0316.business.ai.persist.service.AiChatSessionService;
import com.byebye0316.business.ai.persist.service.AiUsageLogService;
import com.byebye0316.core.quota.service.TokenQuotaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * AI 对话内部数据落库监听器。
 *
 * <p>会话、消息、调用记录只在这里通过内部 service 写入；不提供对外 CRUD 接口。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiConversationPersistListener {

    private static final String ANONYMOUS_USER_ID = "0";
    private static final int ROLE_USER = 1;
    private static final int ROLE_ASSISTANT = 2;
    private static final int CALL_TYPE_CHAT = 1;
    private static final int STATUS_SUCCESS = 1;
    private static final int STATUS_FAILED = 0;

    private final AiChatSessionService aiChatSessionService;
    private final AiChatMessageService aiChatMessageService;
    private final AiUsageLogService aiUsageLogService;
    private final TokenQuotaService tokenQuotaService;

    @Async("aiPersistenceExecutor")
    @EventListener
    public void persist(AiConversationPersistEvent event) {
        try {
            String userId = event.userId() == null ? ANONYMOUS_USER_ID : event.userId();
            String sessionCode = compact(event.sessionCode(), 32);
            String requestId = compact(event.requestId(), 32);
            String title = firstLine(event.title(), 128);
            if (title.isBlank()) {
                title = "AI 对话";
            }

            String sessionId = aiChatSessionService.resolveOrCreate(userId, sessionCode, title);

            Long userSeq = aiChatMessageService.nextSeqNo(sessionId);
            aiChatMessageService.recordMessage(
                    sessionId,
                    userId,
                    userSeq,
                    ROLE_USER,
                    event.prompt(),
                    requestId,
                    null,
                    STATUS_SUCCESS
            );

            Long assistantSeq = aiChatMessageService.nextSeqNo(sessionId);
            int messageStatus = event.success() ? STATUS_SUCCESS : 2;
            String assistantMessageId = aiChatMessageService.recordMessage(
                    sessionId,
                    userId,
                    assistantSeq,
                    ROLE_ASSISTANT,
                    event.completion(),
                    requestId,
                    event.modelName(),
                    messageStatus
            );

            long promptTokens = event.promptTokens() == null ? 0L : event.promptTokens();
            long completionTokens = event.completionTokens() == null ? 0L : event.completionTokens();
            long totalTokens = event.totalTokens() == null
                    ? promptTokens + completionTokens
                    : event.totalTokens();
            aiUsageLogService.recordUsage(
                    userId,
                    sessionId,
                    assistantMessageId,
                    requestId,
                    event.providerCode(),
                    event.modelName(),
                    CALL_TYPE_CHAT,
                    promptTokens,
                    completionTokens,
                    totalTokens,
                    event.latencyMs(),
                    event.success() ? STATUS_SUCCESS : STATUS_FAILED,
                    event.success() ? null : "MODEL_ERROR",
                    event.success() ? null : event.errorMessage()
            );

            // 成功的对话按实际消耗扣减可用额度；若 QuotaInterceptor 已按次扣减则跳过，避免重复扣
            if (event.success() && totalTokens > 0 && !event.quotaSettled()) {
                tokenQuotaService.consume(userId, totalTokens);
            }

            String summary = event.success() ? event.completion() : event.errorMessage();
            aiChatSessionService.touch(sessionId, firstLine(summary, 128));
        } catch (Exception exception) {
            log.error("Persist AI conversation failed", exception);
        }
    }

    private String firstLine(String value, int max) {
        if (value == null) {
            return "";
        }
        String normalized = value.lines().findFirst().orElse("").trim();
        return normalized.length() <= max ? normalized : normalized.substring(0, max);
    }

    private String compact(String value, int max) {
        if (value == null || value.isBlank()) {
            return "0".repeat(max);
        }
        String normalized = value.replace("-", "");
        return normalized.length() <= max ? normalized : normalized.substring(0, max);
    }
}
