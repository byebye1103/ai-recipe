package com.byebye0316.business.ai;

import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.byebye0316.business.ai.util.AgUiEventUtil;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import reactor.core.publisher.Flux;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用桩 ChatModel 验证 ReactAgent 图流的端到端行为：
 * 模型先发起工具调用 → 图内执行工具 → 二轮给出最终回答，
 * 校验 AG-UI 事件流包含工具调用与最终文本。
 */
class ReactAgentAgUiIntegrationTest {

    @Test
    void shouldStreamToolCallAndFinalTextThroughReactAgent() throws Exception {
        ChatModel stubModel = new StubChatModel();
        ToolCallback weatherTool = new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder()
                                     .name("get_weather")
                                     .description("查询天气")
                                     .inputSchema("{\"type\":\"object\",\"properties\":{\"city\":{\"type\":\"string\"}}}")
                                     .build();
            }

            @Override
            public String call(String toolInput) {
                return "{\"temp\":25}";
            }
        };

        ReactAgent agent = ReactAgent.builder()
                                     .name("test-agent")
                                     .model(stubModel)
                                     .tools(weatherTool)
                                     .build();

        Flux<NodeOutput> upstream = agent.stream(java.util.Map.of(
                "messages",
                List.of(new org.springframework.ai.chat.messages.UserMessage("北京天气"))
        ),
                RunnableConfig.builder().threadId("t1").build())
                                         .doOnNext(output -> {
                                             if (output instanceof com.alibaba.cloud.ai.graph.streaming.StreamingOutput<?> so) {
                                                 assertTrue(so.getOriginData() instanceof ChatResponse
                                                         || so.message() != null
                                                         || so.chunk() != null,
                                                         "流式输出应携带数据");
                                             }
                                         });

        List<String> events = new AgUiEventUtil(new JsonMapper())
                .toAgentEvents(upstream, "thread-1", "run-1", false)
                .collectList()
                .block();

        assertTrue(events != null && events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_STARTED\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_START\"")
                && e.contains("get_weather")), "应包含工具调用开始事件，实际：" + events);
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_ARGS\"")));
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TOOL_CALL_RESULT\"")
                && e.contains("temp")), "应包含工具结果事件，实际：" + events);
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"TEXT_MESSAGE_CONTENT\"")
                && e.contains("完成")), "应包含最终文本，实际：" + events);
        assertTrue(events.stream().anyMatch(e -> e.contains("\"type\":\"RUN_FINISHED\"")));
    }

    /** 桩模型：首轮返回工具调用，收到工具结果后返回最终文本 */
    static class StubChatModel implements ChatModel {

        @Override
        public ChatResponse call(Prompt prompt) {
            return new ChatResponse(List.of(new Generation(nextMessage(prompt))));
        }

        @Override
        public Flux<ChatResponse> stream(Prompt prompt) {
            return Flux.just(new ChatResponse(List.of(new Generation(nextMessage(prompt)))));
        }

        private AssistantMessage nextMessage(Prompt prompt) {
            boolean toolResultReceived = prompt.getInstructions().stream()
                                               .anyMatch(m -> m.getMessageType() == MessageType.TOOL);
            if (toolResultReceived) {
                return AssistantMessage.builder().content("完成").build();
            }
            AssistantMessage.ToolCall toolCall =
                    new AssistantMessage.ToolCall("tc-1", "function", "get_weather", "{\"city\":\"北京\"}");
            return AssistantMessage.builder()
                                   .content("")
                                   .toolCalls(List.of(toolCall))
                                   .build();
        }
    }

    @Test
    void shouldRestoreHistoryFromSharedSaverAcrossAgentInstances() throws Exception {
        MemorySaver saver = new MemorySaver();
        RecordingChatModel model = new RecordingChatModel();

        // 第一轮：新 agent 实例，输入"你好"
        ReactAgent first = ReactAgent.builder()
                                     .name("t")
                                     .model(model)
                                     .saver(saver)
                                     .build();
        first.stream(java.util.Map.of(
                "messages",
                List.of(new org.springframework.ai.chat.messages.UserMessage("你好"))
        ), RunnableConfig.builder().threadId("u1:t-1").build()).blockLast();

        // 第二轮：新 agent 实例（模拟服务重启后重建），同一 saver，同一 threadId，只传最新消息
        ReactAgent second = ReactAgent.builder()
                                      .name("t")
                                      .model(model)
                                      .saver(saver)
                                      .build();
        second.stream(java.util.Map.of(
                "messages",
                List.of(new org.springframework.ai.chat.messages.UserMessage("第二轮"))
        ), RunnableConfig.builder().threadId("u1:t-1").build()).blockLast();

        // 模型第二轮收到的指令应包含第一轮的用户消息与助手回复（checkpoint 恢复生效）
        List<org.springframework.ai.chat.messages.Message> lastPrompt = model.lastInstructions();
        assertTrue(lastPrompt.stream().anyMatch(m -> "你好".equals(m.getText())),
                "应恢复第一轮用户消息：" + lastPrompt);
        assertTrue(lastPrompt.stream().anyMatch(m -> "第1轮回复".equals(m.getText())),
                "应恢复第一轮助手回复：" + lastPrompt);
        assertTrue(lastPrompt.stream().anyMatch(m -> "第二轮".equals(m.getText())));
    }

    /** 纯文本桩模型：每轮返回“第N轮回复”，并记录最后一次收到的指令 */
    static class RecordingChatModel implements ChatModel {

        private final java.util.concurrent.atomic.AtomicInteger counter = new java.util.concurrent.atomic.AtomicInteger();
        private volatile List<org.springframework.ai.chat.messages.Message> lastInstructions = List.of();

        List<org.springframework.ai.chat.messages.Message> lastInstructions() {
            return lastInstructions;
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            lastInstructions = prompt.getInstructions();
            return new ChatResponse(List.of(new Generation(AssistantMessage.builder()
                                                                           .content("第" + counter.incrementAndGet() + "轮回复")
                                                                           .build())));
        }

        @Override
        public Flux<ChatResponse> stream(Prompt prompt) {
            return Flux.just(call(prompt));
        }
    }
}
