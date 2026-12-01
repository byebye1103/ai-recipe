package com.byebye0316.business.ai.util;

import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.action.InterruptionMetadata;
import com.alibaba.cloud.ai.graph.streaming.StreamingOutput;
import com.byebye0316.common.ai.interceptor.ModelServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * 把 Spring AI 的响应流组装成 AG-UI 事件 JSON 流。
 *
 * <p>只负责协议映射，不做 SSE 包装、不落库。调用方只需把返回的 Flux&lt;String&gt;
 * 以 text/event-stream 返回，Spring 会自动把每个字符串写成一条 SSE data。</p>
 */
@Component
@RequiredArgsConstructor
public class AgUiEventUtil {

    private static final String PROTOCOL_VERSION = "1.0";

    private static final String RUN_STARTED = "RUN_STARTED";
    private static final String RUN_FINISHED = "RUN_FINISHED";
    private static final String RUN_ERROR = "RUN_ERROR";
    private static final String TEXT_MESSAGE_START = "TEXT_MESSAGE_START";
    private static final String TEXT_MESSAGE_CONTENT = "TEXT_MESSAGE_CONTENT";
    private static final String TEXT_MESSAGE_END = "TEXT_MESSAGE_END";
    private static final String TOOL_CALL_START = "TOOL_CALL_START";
    private static final String TOOL_CALL_ARGS = "TOOL_CALL_ARGS";
    private static final String TOOL_CALL_END = "TOOL_CALL_END";
    private static final String TOOL_CALL_RESULT = "TOOL_CALL_RESULT";
    private static final String STATE_SNAPSHOT = "STATE_SNAPSHOT";
    private static final String RAW = "RAW";
    private static final String CUSTOM = "CUSTOM";
    private static final String REASONING_START = "REASONING_START";
    private static final String REASONING_MESSAGE_START = "REASONING_MESSAGE_START";
    private static final String REASONING_MESSAGE_CONTENT = "REASONING_MESSAGE_CONTENT";
    private static final String REASONING_MESSAGE_END = "REASONING_MESSAGE_END";
    private static final String REASONING_END = "REASONING_END";

    private final ObjectMapper objectMapper;

    /**
     * 把 Spring AI Alibaba ReactAgent 的图流（Flux&lt;NodeOutput&gt;）组装成 AG-UI 事件流。
     * <p>模型流式块以 StreamingOutput（originData 为 ChatResponse）发出，
     * 工具执行结果以 StreamingOutput（message 为 ToolResponseMessage）发出；
     * 非 StreamingOutput 的节点收尾输出只取 tokenUsage，内容不重复消费（增量已随流式块发出）。
     */
    public Flux<String> toAgentEvents(
            Flux<NodeOutput> upstream,
            String threadId,
            String runId,
            boolean reasoningEnabled
    ) {
        return Flux.defer(() -> {
            String messageId = random32();
            String reasoningMessageId = random32();
            AtomicBoolean textStarted = new AtomicBoolean(false);
            AtomicBoolean reasoningStarted = new AtomicBoolean(false);
            AtomicBoolean stateSent = new AtomicBoolean(false);
            AtomicBoolean closed = new AtomicBoolean(false);
            Map<String, String> openToolCalls = new LinkedHashMap<>();
            AtomicReference<Map<String, Object>> usage = new AtomicReference<>();
            AtomicReference<InterruptionMetadata> interruption = new AtomicReference<>();
            StringBuilder completion = new StringBuilder();

            Flux<String> head = Flux.just(json(event(RUN_STARTED, e -> {
                e.put("threadId", threadId);
                e.put("runId", runId);
                e.put("protocolVersion", PROTOCOL_VERSION);
            })));

            Flux<String> body = upstream.concatMap(output -> Flux.fromIterable(
                    toAgentChunkEvents(
                            output,
                            messageId,
                            reasoningMessageId,
                            textStarted,
                            reasoningStarted,
                            reasoningEnabled,
                            stateSent,
                            openToolCalls,
                            usage,
                            interruption,
                            completion
                    )
            ));

            Flux<String> tail = Flux.defer(() -> Flux.fromIterable(
                    closeEvents(
                            closed,
                            messageId,
                            reasoningMessageId,
                            textStarted,
                            reasoningStarted,
                            openToolCalls,
                            usage,
                            interruption,
                            completion,
                            true,
                            null,
                            threadId,
                            runId
                    )
            ));

            return Flux.concat(head, body, tail)
                       .onErrorResume(throwable -> Flux.fromIterable(
                               closeEvents(
                                       closed,
                                       messageId,
                                       reasoningMessageId,
                                       textStarted,
                                       reasoningStarted,
                                       openToolCalls,
                                       usage,
                                       interruption,
                                       completion,
                                       false,
                                       throwable,
                                       threadId,
                                       runId
                               )
                       ));
        });
    }

    private List<String> toAgentChunkEvents(
            NodeOutput output,
            String messageId,
            String reasoningMessageId,
            AtomicBoolean textStarted,
            AtomicBoolean reasoningStarted,
            boolean reasoningEnabled,
            AtomicBoolean stateSent,
            Map<String, String> openToolCalls,
            AtomicReference<Map<String, Object>> usage,
            AtomicReference<InterruptionMetadata> interruption,
            StringBuilder completion
    ) {
        List<String> events = new ArrayList<>();
        if (output == null) {
            return events;
        }
        // HITL 中断：记录待确认的工具调用，closeEvents 据此发 interrupt outcome
        if (output instanceof InterruptionMetadata metadata) {
            interruption.set(metadata);
            return events;
        }
        if (output instanceof StreamingOutput<?> streaming) {
            Object originData = streaming.getOriginData();
            if (originData instanceof org.springframework.ai.chat.model.ChatResponse chatResponse) {
                return toChunkEvents(
                        new ChatClientResponse(chatResponse, Map.of()),
                        messageId,
                        reasoningMessageId,
                        textStarted,
                        reasoningStarted,
                        reasoningEnabled,
                        stateSent,
                        openToolCalls,
                        usage,
                        completion
                );
            }
            // 工具结果可能通过 message() 或 originData 携带
            if (streaming.message() instanceof ToolResponseMessage toolMessage) {
                appendToolResultEvents(toolMessage, events);
            } else if (originData instanceof ToolResponseMessage originToolMessage) {
                appendToolResultEvents(originToolMessage, events);
            }
            return events;
        }
        if (output.tokenUsage() != null) {
            usage.set(toTokenUsage(output.node(), output.tokenUsage()));
        }
        return events;
    }

    /** 提取节点输出中的助手增量文本（来自流式块的 ChatResponse），供调用方做落库累积 */
    public String agentChunkText(NodeOutput output) {
        if (output instanceof StreamingOutput<?> streaming
                && streaming.getOriginData() instanceof org.springframework.ai.chat.model.ChatResponse response) {
            return assistantText(new ChatClientResponse(response, Map.of()));
        }
        return "";
    }

    /** 提取节点输出中的 token 用量（流式块元数据优先，节点收尾用量兜底），无则返回 null */
    public long[] agentChunkUsage(NodeOutput output) {
        if (output == null) {
            return null;
        }
        Usage usage = null;
        if (output instanceof StreamingOutput<?> streaming
                && streaming.getOriginData() instanceof org.springframework.ai.chat.model.ChatResponse response
                && response.getMetadata() != null) {
            usage = response.getMetadata().getUsage();
        }
        if (usage == null) {
            usage = output.tokenUsage();
        }
        if (usage == null) {
            return null;
        }
        long p = usage.getPromptTokens() == null ? 0L : usage.getPromptTokens();
        long c = usage.getCompletionTokens() == null ? 0L : usage.getCompletionTokens();
        long t = usage.getTotalTokens() == null ? p + c : usage.getTotalTokens();
        return new long[]{p, c, t};
    }

    /**
     * 以 ChatClientResponse 为输入，保留 advisor context。
     */
    public Flux<String> toEvents(
            Flux<ChatClientResponse> upstream,
            String threadId,
            String runId
    ) {
        return toEvents(upstream, threadId, runId, true);
    }

    public Flux<String> toEvents(
            Flux<ChatClientResponse> upstream,
            String threadId,
            String runId,
            boolean reasoningEnabled
    ) {
        return Flux.defer(() -> {
            String messageId = random32();
            String reasoningMessageId = random32();
            AtomicBoolean textStarted = new AtomicBoolean(false);
            AtomicBoolean reasoningStarted = new AtomicBoolean(false);
            AtomicBoolean stateSent = new AtomicBoolean(false);
            AtomicBoolean closed = new AtomicBoolean(false);
            Map<String, String> openToolCalls = new LinkedHashMap<>();
            AtomicReference<Map<String, Object>> usage = new AtomicReference<>();
            AtomicReference<InterruptionMetadata> interruption = new AtomicReference<>();
            StringBuilder completion = new StringBuilder();

            Flux<String> head = Flux.just(json(event(RUN_STARTED, e -> {
                e.put("threadId", threadId);
                e.put("runId", runId);
                e.put("protocolVersion", PROTOCOL_VERSION);
            })));

            Flux<String> body = upstream.concatMap(response -> Flux.fromIterable(
                    toChunkEvents(
                            response,
                            messageId,
                            reasoningMessageId,
                            textStarted,
                            reasoningStarted,
                            reasoningEnabled,
                            stateSent,
                            openToolCalls,
                            usage,
                            completion
                    )
            ));

            Flux<String> tail = Flux.defer(() -> Flux.fromIterable(
                    closeEvents(
                            closed,
                            messageId,
                            reasoningMessageId,
                            textStarted,
                            reasoningStarted,
                            openToolCalls,
                            usage,
                            interruption,
                            completion,
                            true,
                            null,
                            threadId,
                            runId
                    )
            ));

            return Flux.concat(head, body, tail)
                       .onErrorResume(throwable -> Flux.fromIterable(
                               closeEvents(
                                       closed,
                                       messageId,
                                       reasoningMessageId,
                                       textStarted,
                                       reasoningStarted,
                                       openToolCalls,
                                       usage,
                                       interruption,
                                       completion,
                                       false,
                                       throwable,
                                       threadId,
                                       runId
                               )
                       ));
        });
    }

    /**
     * 以底层 ChatResponse 为输入；没有 advisor context 时使用这个重载即可。
     */
    public Flux<String> toEventsFromChatResponse(
            Flux<ChatResponse> upstream,
            String threadId,
            String runId
    ) {
        return toEvents(upstream.map(response -> new ChatClientResponse(response, Map.of())), threadId, runId);
    }

    /**
     * 生成一条完整的助手文本消息事件流（RUN_STARTED → 文本消息 → RUN_FINISHED）。
     * 供额度不足等即时提示使用：前端按正常消息气泡展示，调用方不触发持久化事件即可不落库。
     */
    public Flux<String> toTextEvent(String text, String threadId, String runId) {
        String messageId = random32();
        return Flux.defer(() -> Flux.fromIterable(List.of(
                json(event(RUN_STARTED, e -> {
                    e.put("threadId", threadId);
                    e.put("runId", runId);
                    e.put("protocolVersion", PROTOCOL_VERSION);
                })),
                json(event(TEXT_MESSAGE_START, e -> {
                    e.put("messageId", messageId);
                    e.put("role", "assistant");
                })),
                json(event(TEXT_MESSAGE_CONTENT, e -> {
                    e.put("messageId", messageId);
                    e.put("delta", text);
                })),
                json(event(TEXT_MESSAGE_END, e -> e.put("messageId", messageId))),
                json(event(RUN_FINISHED, e -> {
                    e.put("threadId", threadId);
                    e.put("runId", runId);
                    e.put("result", text);
                }))
        )));
    }

    /**
     * 供内部落库事件提取助手完整文本，避免 Controller 再写一份解析逻辑。
     */
    public String assistantText(ChatClientResponse response) {
        if (response == null || response.chatResponse() == null) {
            return "";
        }
        List<Generation> results = response.chatResponse().getResults();
        if (results == null || results.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (Generation generation : results) {
            if (generation == null || !(generation.getOutput() instanceof AssistantMessage assistant)) {
                continue;
            }
            if (assistant.getText() != null) {
                text.append(assistant.getText());
            }
        }
        return text.toString();
    }

    private List<String> toChunkEvents(
            ChatClientResponse response,
            String messageId,
            String reasoningMessageId,
            AtomicBoolean textStarted,
            AtomicBoolean reasoningStarted,
            boolean reasoningEnabled,
            AtomicBoolean stateSent,
            Map<String, String> openToolCalls,
            AtomicReference<Map<String, Object>> usage,
            StringBuilder completion
    ) {
        List<String> events = new ArrayList<>();
        if (response == null) {
            return events;
        }

        if (!stateSent.getAndSet(true)
                && response.context() != null
                && !response.context().isEmpty()) {
            events.add(json(event(STATE_SNAPSHOT, e -> e.put("snapshot", objectMapper.valueToTree(response.context())))));
        }

        ChatResponse chatResponse = response.chatResponse();
        if (chatResponse == null) {
            return events;
        }

        ChatResponseMetadata responseMetadata = chatResponse.getMetadata();
        if (responseMetadata != null && responseMetadata.getUsage() != null) {
            usage.set(toTokenUsage(responseMetadata.getModel(), responseMetadata.getUsage()));
        }

        List<Generation> results = chatResponse.getResults();
        if (results == null || results.isEmpty()) {
            return events;
        }

        for (Generation generation : results) {
            if (generation == null) {
                continue;
            }
            Message message = generation.getOutput();
            if (message == null) {
                continue;
            }

            if (message instanceof AssistantMessage assistant) {
                if (reasoningEnabled) {
                    appendReasoningEvents(assistant, reasoningMessageId, reasoningStarted, events);
                }
                appendAssistantEvents(assistant, messageId, reasoningMessageId, textStarted, reasoningStarted, openToolCalls, completion, events);
            } else if (message instanceof ToolResponseMessage toolMessage) {
                appendToolResultEvents(toolMessage, events);
            } else {
                appendRawMessage(message, events);
            }

            ChatGenerationMetadata generationMetadata = generation.getMetadata();
            if (generationMetadata != null && StringUtils.hasText(generationMetadata.getFinishReason())) {
                events.add(json(event(CUSTOM, e -> {
                    e.put("name", "FINISH_REASON");
                    e.put("value", generationMetadata.getFinishReason());
                })));
            }
        }
        return events;
    }

    private void appendReasoningEvents(
            AssistantMessage assistant,
            String reasoningMessageId,
            AtomicBoolean reasoningStarted,
            List<String> events
    ) {
        Map<String, Object> metadata = assistant.getMetadata();
        if (metadata == null) {
            return;
        }
        Object raw = metadata.get("reasoningContent");
        String reasoning = raw == null ? "" : String.valueOf(raw);
        if (reasoning.isEmpty()) {
            return;
        }

        if (reasoningStarted.compareAndSet(false, true)) {
            events.add(json(event(REASONING_START, e -> e.put("messageId", reasoningMessageId))));
            events.add(json(event(REASONING_MESSAGE_START, e -> {
                e.put("messageId", reasoningMessageId);
                e.put("role", "reasoning");
            })));
        }
        events.add(json(event(REASONING_MESSAGE_CONTENT, e -> {
            e.put("messageId", reasoningMessageId);
            e.put("delta", reasoning);
        })));
    }

    private void appendAssistantEvents(
            AssistantMessage assistant,
            String messageId,
            String reasoningMessageId,
            AtomicBoolean textStarted,
            AtomicBoolean reasoningStarted,
            Map<String, String> openToolCalls,
            StringBuilder completion,
            List<String> events
    ) {
        String text = assistant.getText();
        if (text != null && !text.isEmpty()) {
            if (reasoningStarted.compareAndSet(true, false)) {
                events.add(json(event(REASONING_MESSAGE_END, e -> e.put("messageId", reasoningMessageId))));
                events.add(json(event(REASONING_END, e -> e.put("messageId", reasoningMessageId))));
            }
            if (textStarted.compareAndSet(false, true)) {
                events.add(json(event(TEXT_MESSAGE_START, e -> {
                    e.put("messageId", messageId);
                    e.put("role", "assistant");
                })));
            }
            events.add(json(event(TEXT_MESSAGE_CONTENT, e -> {
                e.put("messageId", messageId);
                e.put("delta", text);
            })));
            completion.append(text);
        }

        List<ToolCall> toolCalls = assistant.getToolCalls();
        if (toolCalls == null || toolCalls.isEmpty()) {
            return;
        }
        for (ToolCall toolCall : toolCalls) {
            if (toolCall == null) {
                continue;
            }
            String name = StringUtils.hasText(toolCall.name()) ? toolCall.name() : "tool";
            String key = StringUtils.hasText(toolCall.id()) ? toolCall.id() : "name:" + name;
            boolean isNew = !openToolCalls.containsKey(key);
            String toolCallId = openToolCalls.computeIfAbsent(key, ignored -> random32());

            if (isNew) {
                events.add(json(event(TOOL_CALL_START, e -> {
                    e.put("toolCallId", toolCallId);
                    e.put("toolCallName", name);
                    e.put("parentMessageId", messageId);
                })));
            }
            if (toolCall.arguments() != null) {
                events.add(json(event(TOOL_CALL_ARGS, e -> {
                    e.put("toolCallId", toolCallId);
                    e.put("delta", toolCall.arguments());
                })));
            }
        }
    }

    private void appendToolResultEvents(ToolResponseMessage message, List<String> events) {
        List<ToolResponse> responses = message.getResponses();
        if (responses == null || responses.isEmpty()) {
            return;
        }
        for (ToolResponse response : responses) {
            if (response == null) {
                continue;
            }
            String toolCallId = StringUtils.hasText(response.id()) ? response.id() : random32();
            String content = response.responseData() == null ? "" : response.responseData();
            events.add(json(event(TOOL_CALL_RESULT, e -> {
                e.put("messageId", random32());
                e.put("toolCallId", toolCallId);
                e.put("content", content);
                e.put("role", "tool");
            })));
        }
    }

    private void appendRawMessage(Message message, List<String> events) {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("messageType", message.getMessageType() == null ? null : message.getMessageType().name());
        raw.put("text", message.getText());
        raw.put("metadata", message.getMetadata());
        events.add(json(event(RAW, e -> {
            e.put("source", "spring-ai");
            e.put("event", raw);
        })));
    }

    private List<String> closeEvents(
            AtomicBoolean closed,
            String messageId,
            String reasoningMessageId,
            AtomicBoolean textStarted,
            AtomicBoolean reasoningStarted,
            Map<String, String> openToolCalls,
            AtomicReference<Map<String, Object>> usage,
            AtomicReference<InterruptionMetadata> interruption,
            StringBuilder completion,
            boolean success,
            Throwable throwable,
            String threadId,
            String runId
    ) {
        if (!closed.compareAndSet(false, true)) {
            return List.of();
        }

        List<String> events = new ArrayList<>();
        if (reasoningStarted.get()) {
            events.add(json(event(REASONING_MESSAGE_END, e -> e.put("messageId", reasoningMessageId))));
            events.add(json(event(REASONING_END, e -> e.put("messageId", reasoningMessageId))));
        }
        if (textStarted.get()) {
            events.add(json(event(TEXT_MESSAGE_END, e -> e.put("messageId", messageId))));
        }
        for (String toolCallId : openToolCalls.values()) {
            events.add(json(event(TOOL_CALL_END, e -> e.put("toolCallId", toolCallId))));
        }

        if (success) {
            InterruptionMetadata pending = interruption.get();
            if (pending != null) {
                // HITL：发 AG-UI 标准 interrupt outcome，interrupts 携带待确认工具供前端弹窗
                events.add(json(event(RUN_FINISHED, e -> {
                    e.put("threadId", threadId);
                    e.put("runId", runId);
                    e.put("outcome", interruptOutcome(pending));
                })));
            } else {
                events.add(json(event(RUN_FINISHED, e -> {
                    e.put("threadId", threadId);
                    e.put("runId", runId);
                    e.put("result", completion.toString());
                    putUsage(e, usage.get());
                })));
            }
        } else {
            events.add(json(event(RUN_ERROR, e -> {
                e.put("message", throwable == null || throwable.getMessage() == null
                        ? "模型调用失败"
                        : throwable.getMessage());
                e.put("code", throwable instanceof ModelServiceException serviceException
                        ? serviceException.code()
                        : "MODEL_ERROR");
                putUsage(e, usage.get());
            })));
        }
        return events;
    }

    /**
     * 把 AG-UI resume 条目还原成框架的 InterruptionMetadata。
     * interruptId 即 toolCallId；status=resolved 视为批准，cancelled 视为拒绝；
     * payload.arguments 非空时按 EDITED（用户改了参数）处理。
     */
    public InterruptionMetadata toHumanFeedback(List<com.byebye0316.business.ai.dto.AiQueryRequest.ResumeEntry> resumes) {
        InterruptionMetadata.Builder builder = InterruptionMetadata.builder();
        if (resumes == null) {
            return builder.build();
        }
        for (com.byebye0316.business.ai.dto.AiQueryRequest.ResumeEntry entry : resumes) {
            if (entry == null) {
                continue;
            }
            Object payload = entry.payload();
            Map<?, ?> payloadMap = payload instanceof Map<?, ?> m ? m : Map.of();
            boolean approved = "resolved".equalsIgnoreCase(entry.status());
            String arguments = str(payloadMap.get("arguments"));
            InterruptionMetadata.ToolFeedback.FeedbackResult result = !approved
                    ? InterruptionMetadata.ToolFeedback.FeedbackResult.REJECTED
                    : arguments != null && !arguments.isBlank()
                            ? InterruptionMetadata.ToolFeedback.FeedbackResult.EDITED
                            : InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED;
            builder.addToolFeedback(InterruptionMetadata.ToolFeedback.builder()
                                            .id(entry.interruptId())
                                            .name(str(payloadMap.get("name")))
                                            .arguments(arguments)
                                            .result(result)
                                            .build());
        }
        return builder.build();
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /** 把框架的中断元数据转成 AG-UI RUN_FINISHED.outcome.interrupt 结构 */
    private Map<String, Object> interruptOutcome(InterruptionMetadata metadata) {
        List<Map<String, Object>> interrupts = new ArrayList<>();
        for (InterruptionMetadata.ToolFeedback feedback : metadata.toolFeedbacks()) {
            if (feedback == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", feedback.getId());
            item.put("reason", "tool_approval");
            item.put("message", StringUtils.hasText(feedback.getDescription())
                    ? feedback.getDescription()
                    : "AI 请求调用工具 " + feedback.getName() + "，是否允许？");
            item.put("toolCallId", feedback.getId());
            if (StringUtils.hasText(feedback.getName())) {
                item.put("name", feedback.getName());
            }
            if (StringUtils.hasText(feedback.getArguments())) {
                item.put("arguments", feedback.getArguments());
            }
            // 让前端能构造批准/拒绝 + 改参数的回复表单
            item.put("responseSchema", Map.of(
                    "type", "object",
                    "properties", Map.of(
                            "approved", Map.of("type", "boolean", "description", "是否批准执行该工具"),
                            "arguments", Map.of("type", "string", "description", "可选：修改后的工具参数 JSON")
                    ),
                    "required", List.of("approved")
            ));
            interrupts.add(item);
        }
        Map<String, Object> outcome = new LinkedHashMap<>();
        outcome.put("type", "interrupt");
        outcome.put("interrupts", interrupts);
        return outcome;
    }

    private void putUsage(Map<String, Object> event, Map<String, Object> tokenUsage) {
        if (tokenUsage == null) {
            return;
        }
        event.put("usage", List.of(tokenUsage));
    }

    private Map<String, Object> toTokenUsage(String model, Usage usage) {
        Map<String, Object> tokenUsage = new LinkedHashMap<>();
        tokenUsage.put("provider", "spring-ai");
        tokenUsage.put("model", model);
        tokenUsage.put("inputTokens", usage.getPromptTokens());
        tokenUsage.put("outputTokens", usage.getCompletionTokens());
        tokenUsage.put("totalTokens", usage.getTotalTokens());
        return tokenUsage;
    }

    private Map<String, Object> event(String type, Consumer<Map<String, Object>> filler) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", type);
        filler.accept(event);
        return event;
    }

    private String json(Map<String, Object> event) {
        return objectMapper.writeValueAsString(event);
    }

    private String random32() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
