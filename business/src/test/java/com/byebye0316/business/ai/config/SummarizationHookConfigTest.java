package com.byebye0316.business.ai.config;

import com.alibaba.cloud.ai.graph.agent.hook.summarization.SummarizationHook;
import com.byebye0316.common.ai.config.AiProp;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

/**
 * 上下文压缩 hook 开关逻辑：trigger-tokens > 0 时构建 hook，<= 0 时返回 null 关闭
 */
class SummarizationHookConfigTest {

    private final AgentGuardConfig config = new AgentGuardConfig();
    private final ChatModel chatModel = mock(ChatModel.class);

    @Test
    void disabledWhenTriggerTokensNotPositive() {
        AiProp aiProp = new AiProp();
        aiProp.getSummarization().setTriggerTokens(0);
        assertNull(config.summarizationHook(chatModel, aiProp));
    }

    @Test
    void builtWithConfiguredValues() {
        AiProp aiProp = new AiProp();
        aiProp.getSummarization().setTriggerTokens(8000);
        aiProp.getSummarization().setMessagesToKeep(6);
        aiProp.getSummarization().setKeepFirstUserMessage(false);
        SummarizationHook hook = config.summarizationHook(chatModel, aiProp);
        assertNotNull(hook);
        assertEquals("Summarization", hook.getName());
    }

    @Test
    void enabledByDefault() {
        AiProp aiProp = new AiProp();
        assertNotNull(config.summarizationHook(chatModel, aiProp));
    }
}
