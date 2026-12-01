package com.byebye0316.business.ai.config;

import com.alibaba.cloud.ai.graph.agent.hook.modelcalllimit.ModelCallLimitHook;
import com.alibaba.cloud.ai.graph.agent.hook.hip.HumanInTheLoopHook;
import com.alibaba.cloud.ai.graph.agent.hook.summarization.SummarizationHook;
import com.alibaba.cloud.ai.graph.agent.hook.TokenCounter;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.toolretry.ToolRetryInterceptor;
import com.byebye0316.core.quota.service.TokenQuotaService;
import com.byebye0316.common.ai.interceptor.ModelErrorInterceptor;
import com.byebye0316.business.ai.interceptor.QuotaInterceptor;
import com.byebye0316.common.ai.config.AiProp;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * ReactAgent 守护组件：
 * - ModelCallLimitHook：ReAct 循环单轮最多 10 次模型调用，超限优雅结束（END），防死循环烧额度
 * - ModelRetryInterceptor：模型调用失败自动重试（指数退避，最多 3 次）
 * - ToolRetryInterceptor：工具调用失败重试（最多 2 次），重试耗尽后转为文本结果回给模型自行修正
 */
@Configuration
public class AgentGuardConfig {

    private static final int MAX_MODEL_CALLS_PER_RUN = 10;

    @Bean
    public ModelCallLimitHook modelCallLimitHook() {
        return ModelCallLimitHook.builder()
                .runLimit(MAX_MODEL_CALLS_PER_RUN)
                .exitBehavior(ModelCallLimitHook.ExitBehavior.END)
                .build();
    }

    @Bean
    public ModelInterceptor modelErrorInterceptor() {
        return new ModelErrorInterceptor();
    }

    @Bean
    public ToolInterceptor toolRetryInterceptor() {
        return ToolRetryInterceptor.builder()
                .maxRetries(2)
                .build();
    }

    @Bean
    public QuotaInterceptor quotaInterceptor(TokenQuotaService tokenQuotaService) {
        return new QuotaInterceptor(tokenQuotaService);
    }

    /**
     * 工具二次确认工厂：每个请求按当前用户实际挂载的工具动态构建 hook。
     * 入参是工具的「实际注册名」（见 RuntimeToolCallback#toolName），
     * 而非 sys_tool.code，保证 builtin/http/mcp 三类工具都能精确命中。
     * 名单为空时返回不拦截任何工具的 hook（功能关闭但可安全注入）。
     */
    @Bean
    public ToolConfirmHookFactory toolConfirmHookFactory() {
        return toolNames -> {
            HumanInTheLoopHook.Builder builder = HumanInTheLoopHook.builder();
            for (String toolName : toolNames) {
                if (toolName == null || toolName.isBlank()) {
                    continue;
                }
                builder.approvalOn(toolName.trim(), "该操作需要您确认后才会执行，请确认是否继续。");
            }
            return builder.build();
        };
    }

    /**
     * 上下文压缩 hook：历史消息超过 ai.summarization.trigger-tokens（近似估算）时，
     * 把更早的消息摘要为一条摘要消息，仅保留最近 messages-to-keep 条，
     * 防止长会话消息无限增长撑爆模型上下文。摘要模型复用当前会话模型。
     * 中文场景 charsPerToken 取 2（偏保守，倾向早触发）。
     * trigger-tokens <= 0 时返回 null 关闭功能，注入方须容忍缺失。
     */
    @Bean
    public SummarizationHook summarizationHook(ChatModel chatModel, AiProp aiProp) {
        AiProp.Summarization summarization = aiProp.getSummarization();
        if (summarization.getTriggerTokens() <= 0) {
            return null;
        }
        return SummarizationHook.builder()
                .model(chatModel)
                .maxTokensBeforeSummary(summarization.getTriggerTokens())
                .messagesToKeep(summarization.getMessagesToKeep())
                .keepFirstUserMessage(summarization.isKeepFirstUserMessage())
                .tokenCounter(TokenCounter.approximateMsgCounter(2))
                .build();
    }

    /** 按工具名列表构建 HITL hook 的工厂，供每请求动态装配 */
    @FunctionalInterface
    public interface ToolConfirmHookFactory {
        HumanInTheLoopHook create(List<String> toolNames);
    }
}
