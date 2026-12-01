package com.byebye0316.common.ai.tool.builtin;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 内置工具注册表：扫描所有 {@link BuiltinToolProvider} 实现中的 @Tool 方法，
 * 生成 MethodToolCallback 并按工具名（须与 sys_tool.code 一致）索引。
 * <p>参数 Schema 由方法签名 + @ToolParam 自动生成，无需手写 JSON Schema。
 */
@Component
public class BuiltinToolRegistry {

    private final Map<String, ToolCallback> callbacks;

    public BuiltinToolRegistry(List<BuiltinToolProvider> providers) {
        this.callbacks = providers.stream()
                .flatMap(provider -> java.util.Arrays.stream(MethodToolCallbackProvider.builder()
                        .toolObjects(provider)
                        .build()
                        .getToolCallbacks()))
                .collect(Collectors.toMap(
                        callback -> callback.getToolDefinition().name(),
                        Function.identity()));
    }

    /** 按工具编码取运行时回调；未注册返回 null */
    public ToolCallback get(String toolCode) {
        return callbacks.get(toolCode);
    }

    /** 全部已注册回调，按编码升序，供启动同步入库使用 */
    public List<ToolCallback> all() {
        return callbacks.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(Map.Entry::getValue)
                .toList();
    }
}
