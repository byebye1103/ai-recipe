package com.byebye0316.common.ai.config;

import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;

/**
 * 按模型提供方类型（ai.type = dashscope / openai / anthropic）构造对话选项。
 * 每次 请求由 AiModelConfig 按类型条件注册对应实现。
 */
@FunctionalInterface
public interface AiChatOptionsFactory {

    /**
     * @param thinkingEnabled 是否开启思考模式
     * @param toolCallbacks   本次请求挂载的工具（可为空列表）
     */
    ChatOptions build(boolean thinkingEnabled, List<ToolCallback> toolCallbacks);
}
