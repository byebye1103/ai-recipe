package com.byebye0316.business.ai.util;

import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.InterruptionMetadata;
import com.alibaba.cloud.ai.graph.streaming.OutputType;
import com.alibaba.cloud.ai.graph.streaming.StreamingOutput;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import reactor.core.publisher.Flux;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgUiEventUtilTest {

    private final JsonMapper objectMapper = new JsonMapper();
    private final AgUiEventUtil util = new AgUiEventUtil(objectMapper);

    @Test
    void shouldMapTextAndToolCallsToAgUiEvents() {
        ToolCall toolCall = new ToolCall("tc-1", "function", "get_weather", "{\"city\":\"Beijing\"}");
        AssistantMessage assistant = AssistantMessage.builder()
                                                     .content("OK")
                                                     .toolCalls(List.of(toolCall))
                                                     .build();
        ChatResponse chatResponse = ChatResponse.builder()
                                                 .generations(List.of(new Generation(assistant)))
                                                 .build();

        List<String> events = util.toEvents(
                Flux.just(new ChatClientResponse(chatResponse, Map.of())),
                "thread-1",
                "run-1"
        ).collectList().block();

        assertTrue(events != null && events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_STARTED\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TEXT_MESSAGE_START\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TEXT_MESSAGE_CONTENT\"")
                && e.contains("\"delta\":\"OK\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_START\"")
                && e.contains("\"toolCallName\":\"get_weather\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_ARGS\"")
                && e.contains("Beijing")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_END\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TEXT_MESSAGE_END\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_FINISHED\"")));
    }

    @Test
    void shouldMapReasoningContentToAgUiEvents() {
        AssistantMessage assistant = AssistantMessage.builder()
                                                     .content("OK")
                                                     .properties(Map.of("reasoningContent", "先分析一下"))
                                                     .build();
        ChatResponse chatResponse = ChatResponse.builder()
                                                 .generations(List.of(new Generation(assistant)))
                                                 .build();

        List<String> events = util.toEvents(
                Flux.just(new ChatClientResponse(chatResponse, Map.of())),
                "thread-reasoning",
                "run-reasoning"
        ).collectList().block();

        assertTrue(events != null && events.stream().anyMatch(e -> e.contains("\"type\":\"REASONING_START\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"REASONING_MESSAGE_START\"")
                && e.contains("\"role\":\"reasoning\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"REASONING_MESSAGE_CONTENT\"")
                && e.contains("先分析一下")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"REASONING_MESSAGE_END\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"REASONING_END\"")));
    }

    @Test
    void shouldSuppressReasoningWhenDisabled() {
        AssistantMessage assistant = AssistantMessage.builder()
                                                     .content("OK")
                                                     .properties(Map.of("reasoningContent", "不应输出"))
                                                     .build();
        ChatResponse chatResponse = ChatResponse.builder()
                                                 .generations(List.of(new Generation(assistant)))
                                                 .build();

        List<String> events = util.toEvents(
                Flux.just(new ChatClientResponse(chatResponse, Map.of())),
                "thread-no-reasoning",
                "run-no-reasoning",
                false
        ).collectList().block();

        assertTrue(events != null && events.stream().noneMatch(e -> e.contains("\"type\":\"REASONING")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TEXT_MESSAGE_CONTENT\"")));
    }

    @Test
    void shouldCloseTextAndEmitRunError() {
        List<String> events = util.toEvents(
                Flux.<ChatClientResponse>error(new IllegalStateException("boom")),
                "thread-2",
                "run-2"
        ).collectList().block();

        assertTrue(events != null && events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_STARTED\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_ERROR\"")
                && e.contains("boom")));
        assertTrue(events.stream().noneMatch(e -> e.contains("\"type\":\"RUN_FINISHED\"")));
    }

    @Test
    void shouldMapAgentNodeOutputsToAgUiEvents() {
        OverAllState state = new OverAllState();
        AssistantMessage textChunk = AssistantMessage.builder().content("你好").build();
        ChatResponse textResponse = ChatResponse.builder()
                                                .generations(List.of(new Generation(textChunk)))
                                                .build();
        ToolResponseMessage.ToolResponse toolResponse =
                new ToolResponseMessage.ToolResponse("tc-1", "get_weather", "{\"temp\":25}");
        ToolResponseMessage toolMessage = ToolResponseMessage.builder()
                                                             .responses(List.of(toolResponse))
                                                             .build();

        StreamingOutput<ToolResponseMessage> toolOutput =
                new StreamingOutput<>(toolMessage, toolMessage, "agent-tool", "agent-tool", state);

        List<NodeOutput> outputs = List.of(
                new StreamingOutput<>(textResponse, "agent-model", "assistant", state, OutputType.AGENT_MODEL_STREAMING),
                toolOutput,
                NodeOutput.of("agent-model", "assistant", state, null)
        );

        List<String> events = util.toAgentEvents(
                Flux.fromIterable(outputs),
                "thread-agent",
                "run-agent",
                false
        ).collectList().block();

        assertTrue(events != null && events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_STARTED\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TEXT_MESSAGE_CONTENT\"")
                && e.contains("你好")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_RESULT\"")
                && e.contains("\"toolCallId\":\"tc-1\"") && e.contains("temp")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_FINISHED\"")));
        // 非 StreamingOutput 的收尾节点不重复产生文本内容
        assertEquals(1, events.stream().filter(e -> e.contains("TEXT_MESSAGE_CONTENT")).count());
    }

    @Test
    void shouldEmitInterruptOutcomeForHumanApproval() {
        InterruptionMetadata metadata = InterruptionMetadata.builder()
                .addToolFeedback(InterruptionMetadata.ToolFeedback.builder()
                                          .id("tc-approve")
                                          .name("dangerous_tool")
                                          .arguments("{\"x\":1}")
                                          .description("AI 请求使用 dangerous_tool，是否批准？")
                                          .result(InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED)
                                          .build())
                .build();

        List<String> events = util.toAgentEvents(
                Flux.just(metadata),
                "thread-hitl",
                "run-hitl",
                false
        ).collectList().block();

        assertTrue(events != null);
        String finished = events.stream().filter(e -> e.contains("\"type\":\"RUN_FINISHED\""))
                                .findFirst().orElse("");
        assertTrue(finished.contains("\"type\":\"interrupt\""), finished);
        assertTrue(finished.contains("\"id\":\"tc-approve\""), finished);
        assertTrue(finished.contains("\"toolCallId\":\"tc-approve\""), finished);
        assertTrue(finished.contains("dangerous_tool"), finished);
        assertTrue(finished.contains("\"responseSchema\""), finished);
        // 中断不是普通成功结束，不应带 result 字段
        assertTrue(!finished.contains("\"result\""), finished);
    }

    @Test
    void shouldMapResumeToHumanFeedback() {
        var approved = new com.byebye0316.business.ai.dto.AiQueryRequest.ResumeEntry(
                "tc-1", "resolved", java.util.Map.of("approved", true));
        var edited = new com.byebye0316.business.ai.dto.AiQueryRequest.ResumeEntry(
                "tc-2", "resolved", java.util.Map.of("approved", true, "arguments", "{\"city\":\"上海\"}"));
        var rejected = new com.byebye0316.business.ai.dto.AiQueryRequest.ResumeEntry(
                "tc-3", "cancelled", java.util.Map.of("approved", false));

        InterruptionMetadata feedback = util.toHumanFeedback(java.util.List.of(approved, edited, rejected));
        var results = feedback.toolFeedbacks();
        assertEquals(3, results.size());
        assertEquals(InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED, results.get(0).getResult());
        assertEquals(InterruptionMetadata.ToolFeedback.FeedbackResult.EDITED, results.get(1).getResult());
        assertEquals("{\"city\":\"上海\"}", results.get(1).getArguments());
        assertEquals(InterruptionMetadata.ToolFeedback.FeedbackResult.REJECTED, results.get(2).getResult());
    }

    @Test
    void shouldExtractAgentChunkTextAndUsage() {
        OverAllState state = new OverAllState();
        AssistantMessage assistant = AssistantMessage.builder().content("增量文本").build();
        ChatResponse chatResponse = ChatResponse.builder()
                                                .generations(List.of(new Generation(assistant)))
                                                .build();
        NodeOutput streaming = new StreamingOutput<>(chatResponse, "agent-model", state);
        NodeOutput plain = NodeOutput.of("agent-model", "assistant", state, null);

        assertEquals("增量文本", util.agentChunkText(streaming));
        assertEquals("", util.agentChunkText(plain));
        assertNull(util.agentChunkUsage(plain));
    }
}
