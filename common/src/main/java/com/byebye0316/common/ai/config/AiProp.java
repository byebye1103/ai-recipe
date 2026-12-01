package com.byebye0316.common.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProp {

    /**
     * 模型提供方类型：dashscope（默认）/ openai / anthropic
     * 决定 AiModelConfig 注册哪种 ChatModel 与选项工厂
     */
    private String type = "dashscope";

    private String modelName;
    private String baseUrl;
    private String apiKey;

    /**
     * 上下文压缩：历史消息超过触发阈值时自动摘要裁剪，防止长会话撑爆模型上下文
     */
    private final Summarization summarization = new Summarization();

    @Data
    public static class Summarization {

        /** 历史超过该 token 数（近似估算）触发摘要压缩，0 = 关闭 */
        private int triggerTokens = 24000;

        /** 压缩后保留的最近消息条数 */
        private int messagesToKeep = 12;

        /** 压缩时保留第一条用户消息，避免摘要丢失任务目标 */
        private boolean keepFirstUserMessage = true;
    }
}
