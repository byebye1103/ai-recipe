package com.byebye0316.business.ai;

import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.action.InterruptionMetadata;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.hook.hip.HumanInTheLoopHook;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证工具二次确认（HITL）的中断 → 恢复全链路：
 * 模型请求调用敏感工具时先中断（工具未执行），人工批准后从 checkpoint 恢复，工具才真正执行。
 */
class HumanInTheLoopIntegrationTest {

    @Test
    void shouldInterruptThenResumeAfterApproval() throws Exception {
        MemorySaver saver = new MemorySaver();
        AtomicInteger toolCalls = new AtomicInteger();
        ToolCallback sensitiveTool = new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder()
                                     .name("delete_data")
                                     .description("删除数据")
                                     .inputSchema("{\"type\":\"object\",\"properties\":{}}")
                                     .build();
            }

            @Override
            public String call(String toolInput) {
                toolCalls.incrementAndGet();
                return "{\"deleted\":true}";
            }
        };
        HumanInTheLoopHook hitl = HumanInTheLoopHook.builder()
                                                     .approvalOn("delete_data", "删除数据需要确认")
                                                     .build();
        ChatModel model = new ToolThenAnswerModel();
        String threadId = "u1:hitl-1";

        // 第一次运行：应因 delete_data  needing approval 而中断，工具不执行
        ReactAgent first = ReactAgent.builder()
                                     .name("t")
                                     .model(model)
                                     .tools(sensitiveTool)
                                     .hooks(hitl)
                                     .saver(saver)
                                     .build();
        List<NodeOutput> firstOutputs = first.stream(
                java.util.Map.of("messages", List.of(new org.springframework.ai.chat.messages.UserMessage("删掉数据"))),
                RunnableConfig.builder().threadId(threadId).build()
        ).collectList().block();

        assertTrue(firstOutputs != null);
        assertTrue(firstOutputs.stream().anyMatch(o -> o instanceof InterruptionMetadata),
                "第一次运行应发出中断元数据，实际：" + firstOutputs);
        assertEquals(0, toolCalls.get(), "中断时工具不应执行");

        // 提取中断里的 toolFeedback id（即 toolCallId）
        InterruptionMetadata interruption = (InterruptionMetadata) firstOutputs.stream()
                .filter(o -> o instanceof InterruptionMetadata).findFirst().orElseThrow();
        String toolCallId = interruption.toolFeedbacks().get(0).getId();

        // 构造人工批准 feedback
        InterruptionMetadata feedback = InterruptionMetadata.builder()
                .addToolFeedback(InterruptionMetadata.ToolFeedback.builder()
                                          .id(toolCallId)
                                          .name("delete_data")
                                          .result(InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED)
                                          .build())
                .build();

        // 第二次运行：带 HUMAN_FEEDBACK 恢复，工具应真正执行
        ReactAgent second = ReactAgent.builder()
                                      .name("t")
                                      .model(model)
                                      .tools(sensitiveTool)
                                      .hooks(hitl)
                                      .saver(saver)
                                      .build();
        List<NodeOutput> secondOutputs = second.stream(
                java.util.Map.of("messages", List.of()),
                RunnableConfig.builder().threadId(threadId).addHumanFeedback(feedback).build()
        ).collectList().block();

        assertTrue(secondOutputs != null);
        assertEquals(1, toolCalls.get(), "恢复批准后工具应执行一次");
    }

    /** 桩模型：首轮请求 delete_data，收到工具结果后给最终回答 */
    static class ToolThenAnswerModel implements ChatModel {
        @Override
        public ChatResponse call(Prompt prompt) {
            return new ChatResponse(List.of(new Generation(next(prompt))));
        }

        @Override
        public Flux<ChatResponse> stream(Prompt prompt) {
            return Flux.just(call(prompt));
        }

        private AssistantMessage next(Prompt prompt) {
            boolean toolResult = prompt.getInstructions().stream()
                                       .anyMatch(m -> m.getMessageType() == MessageType.TOOL);
            if (toolResult) {
                return AssistantMessage.builder().content("已删除").build();
            }
            return AssistantMessage.builder()
                                   .toolCalls(List.of(new AssistantMessage.ToolCall(
                                           "tc-del", "function", "delete_data", "{}")))
                                   .build();
        }
    }
}
