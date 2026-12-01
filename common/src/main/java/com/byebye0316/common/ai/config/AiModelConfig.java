package com.byebye0316.common.ai.config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.byebye0316.common.ai.config.AiProp;
import io.micrometer.observation.ObservationRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 模型 Bean 装配：ai.api-key 存在时生效，按 ai.type 条件注册三种提供方之一。
 * dashscope（默认，Spring AI Alibaba 原生协议）/ openai（OpenAI 兼容协议）/ anthropic（Anthropic 兼容协议）。
 */
@Slf4j
@Configuration
@ConditionalOnProperty(
        prefix = "ai",
        name = "api-key"
)
public class AiModelConfig {

    private static String baseUrlOrNull(AiProp prop) {
        return StringUtils.hasText(prop.getBaseUrl()) ? prop.getBaseUrl() : null;
    }

    /** 百炼 DashScope 原生协议：业务实现基于 Spring AI Alibaba 封装 API */
    @Configuration
    @ConditionalOnProperty(
            prefix = "ai",
            name = "type",
            havingValue = "dashscope",
            matchIfMissing = true
    )
    static class DashScopeTypeConfig {

        private final AiProp aiProp;

        DashScopeTypeConfig(AiProp aiProp) {
            this.aiProp = aiProp;
        }

        @Bean
        public DashScopeApi dashScopeApi() {
            var builder = DashScopeApi.builder().apiKey(aiProp.getApiKey());
            if (StringUtils.hasText(aiProp.getBaseUrl())) {
                builder.baseUrl(aiProp.getBaseUrl());
            }
            log.info("AI provider: dashscope, model={}", aiProp.getModelName());
            return builder.build();
        }

        @Bean
        public ChatModel chatModel(DashScopeApi dashScopeApi, ObservationRegistry observationRegistry) {
            return DashScopeChatModel.builder()
                                     .dashScopeApi(dashScopeApi)
                                     .defaultOptions(DashScopeChatOptions.builder()
                                                                         .model(aiProp.getModelName())
                                                                         .build())
                                     // 手动构建的 ChatModel 默认 NOOP registry，不传则永远不产生观测数据
                                     .observationRegistry(observationRegistry)
                                     .build();
        }

        @Bean
        public AiChatOptionsFactory aiChatOptionsFactory() {
            return (thinkingEnabled, toolCallbacks) -> {
                var builder = DashScopeChatOptions.builder()
                                                  .model(aiProp.getModelName())
                                                  .enableThinking(thinkingEnabled)
                                                  .internalToolExecutionEnabled(Boolean.TRUE);
                if (!toolCallbacks.isEmpty()) {
                    builder.toolCallbacks(toolCallbacks);
                }
                return builder.build();
            };
        }
    }

    /** OpenAI 兼容协议：官方 OpenAI 或任意兼容网关（含百炼 compatible-mode） */
    @Configuration
    @ConditionalOnProperty(
            prefix = "ai",
            name = "type",
            havingValue = "openai"
    )
    static class OpenAiTypeConfig {

        private final AiProp aiProp;

        OpenAiTypeConfig(AiProp aiProp) {
            this.aiProp = aiProp;
        }

        @Bean
        public OpenAiApi openAiApi() {
            var builder = OpenAiApi.builder().apiKey(aiProp.getApiKey());
            if (StringUtils.hasText(aiProp.getBaseUrl())) {
                builder.baseUrl(aiProp.getBaseUrl());
            }
            log.info("AI provider: openai, model={}, baseUrl={}", aiProp.getModelName(), aiProp.getBaseUrl());
            return builder.build();
        }

        @Bean
        public ChatModel chatModel(OpenAiApi openAiApi, ObservationRegistry observationRegistry) {
            return OpenAiChatModel.builder()
                                  .openAiApi(openAiApi)
                                  .defaultOptions(OpenAiChatOptions.builder()
                                                                   .model(aiProp.getModelName())
                                                                   .build())
                                  .observationRegistry(observationRegistry)
                                  .build();
        }

        @Bean
        public AiChatOptionsFactory aiChatOptionsFactory() {
            return (thinkingEnabled, toolCallbacks) -> {
                var builder = OpenAiChatOptions.builder()
                                               .model(aiProp.getModelName())
                                               // DashScope compatible-mode 等网关用 extraBody 传递思考开关
                                               .extraBody(Map.of(
                                                       "enable_thinking",
                                                       thinkingEnabled
                                                                ))
                                               .internalToolExecutionEnabled(Boolean.TRUE);
                if (!toolCallbacks.isEmpty()) {
                    builder.toolCallbacks(toolCallbacks);
                }
                return builder.build();
            };
        }
    }

    /** Anthropic 兼容协议：官方 Claude 或兼容网关 */
    @Configuration
    @ConditionalOnProperty(
            prefix = "ai",
            name = "type",
            havingValue = "anthropic"
    )
    static class AnthropicTypeConfig {

        /** Anthropic 强制要求 max_tokens，思考开启时需大于思考预算 */
        private static final int MAX_TOKENS = 2048;
        private static final int THINKING_MAX_TOKENS = 4096;
        private static final int THINKING_BUDGET_TOKENS = 2048;

        private final AiProp aiProp;

        AnthropicTypeConfig(AiProp aiProp) {
            this.aiProp = aiProp;
        }

        @Bean
        public AnthropicApi anthropicApi() {
            var builder = AnthropicApi.builder().apiKey(aiProp.getApiKey());
            String baseUrl = baseUrlOrNull(aiProp);
            if (baseUrl != null) {
                builder.baseUrl(baseUrl);
            }
            log.info("AI provider: anthropic, model={}, baseUrl={}", aiProp.getModelName(), baseUrl);
            return builder.build();
        }

        @Bean
        public ChatModel chatModel(AnthropicApi anthropicApi, ObservationRegistry observationRegistry) {
            return AnthropicChatModel.builder()
                                     .anthropicApi(anthropicApi)
                                     .defaultOptions(AnthropicChatOptions.builder()
                                                                         .model(aiProp.getModelName())
                                                                         .maxTokens(MAX_TOKENS)
                                                                         .build())
                                     .observationRegistry(observationRegistry)
                                     .build();
        }

        @Bean
        public AiChatOptionsFactory aiChatOptionsFactory() {
            return (boolean thinkingEnabled, List<ToolCallback> toolCallbacks) -> {
                var builder = AnthropicChatOptions.builder()
                                                  .model(aiProp.getModelName())
                                                  .maxTokens(thinkingEnabled ? THINKING_MAX_TOKENS : MAX_TOKENS)
                                                  .internalToolExecutionEnabled(Boolean.TRUE);
                if (thinkingEnabled) {
                    builder.thinking(AnthropicApi.ThinkingType.ENABLED, THINKING_BUDGET_TOKENS);
                }
                if (!toolCallbacks.isEmpty()) {
                    builder.toolCallbacks(toolCallbacks);
                }
                return (ChatOptions) builder.build();
            };
        }
    }
}
