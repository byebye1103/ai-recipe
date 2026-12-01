package com.byebye0316.core.tool.runtime;

import com.byebye0316.core.tool.entity.SysTool;
import com.byebye0316.common.ai.tool.builtin.BuiltinToolRegistry;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * 运行时工具回调：把 sys_tool 中的工具配置包装为 Spring AI ToolCallback，
 * 供模型 function calling 调用。
 * <p>执行分发：builtin → {@link BuiltinToolRegistry}（@Tool 注解方法，按工具编码关联）；
 * http → 真实 POST 调用 endpoint；mcp 暂未接入运行时执行，
 * 调用会返回明确的错误信息，由模型向用户解释。
 */
public class RuntimeToolCallback implements ToolCallback {

    /** 函数名仅允许字母数字下划线连字符，超长截断 */
    private static final int MAX_NAME_LENGTH = 64;
    private static final Set<Character> ILLEGAL_NAME_CHARS = Set.of('.', ' ', '/', ':');
    private static final int MAX_RESPONSE_LENGTH = 4000;
    private static final String DEFAULT_SCHEMA = "{\"type\":\"object\",\"properties\":{}}";

    private final SysTool tool;
    private final ObjectMapper objectMapper;
    private final BuiltinToolRegistry builtinRegistry;
    private final RestClient restClient;

    public RuntimeToolCallback(SysTool tool, ObjectMapper objectMapper,
                               BuiltinToolRegistry builtinRegistry) {
        this.tool = tool;
        this.objectMapper = objectMapper;
        this.builtinRegistry = builtinRegistry;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public ToolDefinition getToolDefinition() {
        // builtin 且已注册：定义直接来自 @Tool 方法（描述与参数 Schema 由注解生成，保证与实现一致）
        ToolCallback builtin = builtinCallback();
        if (builtin != null) {
            return builtin.getToolDefinition();
        }
        return ToolDefinition.builder()
                .name(safeName())
                .description(buildDescription())
                .inputSchema(extractSchema())
                .build();
    }

    /** 该工具是否配置了二次确认（sys_tool.require_confirm） */
    public boolean isRequireConfirm() {
        return tool.getRequireConfirm() != null && tool.getRequireConfirm() == 1;
    }

    /**
     * 实际注册到 agent 的工具名，供 HITL approvalOn 精确匹配。
     * builtin = @Tool 注解名；http/mcp = code 经安全化后的名字。
     * 不能用 sys_tool.code 直接注册，否则含特殊字符时会与模型发出的 tool call 名不匹配。
     */
    public String toolName() {
        return getToolDefinition().name();
    }

    @Override
    public String call(String toolInput) {
        if ("http".equalsIgnoreCase(tool.getToolType()) && StringUtils.hasText(tool.getEndpoint())) {
            return callHttp(toolInput);
        }
        if ("builtin".equalsIgnoreCase(tool.getToolType())) {
            ToolCallback builtin = builtinCallback();
            if (builtin != null) {
                try {
                    return truncate(builtin.call(toolInput));
                } catch (Exception exception) {
                    return objectMapper.writeValueAsString(java.util.Map.of(
                            "error", "内置工具执行失败：" + exception.getMessage()));
                }
            }
            return """
                    {"error":"内置工具 %s 尚无运行时执行器，请向用户说明该工具当前不可用"}"""
                    .formatted(tool.getCode());
        }
        return """
                {"error":"工具类型 %s 暂未接入运行时执行，请向用户说明该工具当前不可用"}"""
                .formatted(tool.getToolType());
    }

    /** builtin 类型且注册表中存在对应的 @Tool 方法回调 */
    private ToolCallback builtinCallback() {
        if ("builtin".equalsIgnoreCase(tool.getToolType())) {
            return builtinRegistry.get(tool.getCode());
        }
        return null;
    }

    private String callHttp(String toolInput) {
        try {
            String body = StringUtils.hasText(toolInput) ? toolInput : "{}";
            String response = restClient.post()
                    .uri(tool.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return truncate(response);
        } catch (Exception exception) {
            return objectMapper.writeValueAsString(java.util.Map.of(
                    "error", "工具调用失败：" + exception.getMessage()));
        }
    }

    private String truncate(String response) {
        if (!StringUtils.hasText(response)) {
            return "{}";
        }
        return response.length() > MAX_RESPONSE_LENGTH
                ? response.substring(0, MAX_RESPONSE_LENGTH) + "...(结果已截断)"
                : response;
    }

    private String safeName() {
        String name = tool.getCode();
        for (Character character : ILLEGAL_NAME_CHARS) {
            name = name.replace(character, '_');
        }
        return name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
    }

    private String buildDescription() {
        return StringUtils.hasText(tool.getDescription())
                ? tool.getName() + "：" + tool.getDescription()
                : tool.getName();
    }

    /** 参数 Schema 取 configJson.paramsSchema，缺失时回落到空对象 Schema */
    private String extractSchema() {
        if (!StringUtils.hasText(tool.getConfigJson())) {
            return DEFAULT_SCHEMA;
        }
        try {
            JsonNode paramsSchema = objectMapper.readTree(tool.getConfigJson()).get("paramsSchema");
            return paramsSchema != null && !paramsSchema.isNull()
                    ? paramsSchema.toString()
                    : DEFAULT_SCHEMA;
        } catch (Exception exception) {
            return DEFAULT_SCHEMA;
        }
    }
}
