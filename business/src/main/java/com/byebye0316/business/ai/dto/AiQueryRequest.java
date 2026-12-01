package com.byebye0316.business.ai.dto;

import java.util.List;
import java.util.Map;

/**
 * AI 对话请求，兼容 AG-UI RunAgentInput 的核心字段。
 */
public record AiQueryRequest(
        String threadId,
        String runId,
        String parentRunId,
        String protocolVersion,
        List<AiQueryMessage> messages,
        List<Object> tools,
        List<Object> context,
        Object state,
        Map<String, Object> forwardedProps,
        List<ResumeEntry> resume
) {
    public record AiQueryMessage(String id, String role, Object content) {
    }

    /** AG-UI 中断恢复条目：用户确认/拒绝后回传 */
    public record ResumeEntry(
            String interruptId,
            String status,
            Object payload
    ) {
    }
}
