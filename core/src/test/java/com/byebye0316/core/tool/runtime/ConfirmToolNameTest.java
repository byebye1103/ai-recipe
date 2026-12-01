package com.byebye0316.core.tool.runtime;

import com.byebye0316.core.tool.entity.SysTool;
import com.byebye0316.common.ai.tool.builtin.BuiltinToolRegistry;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证二次确认名单使用「实际注册名」而非 sys_tool.code：
 * HTTP/MCP 工具的 code 经 safeName 清洗后才注册到模型，用原始 code 注册 approvalOn 会匹配不上。
 */
class ConfirmToolNameTest {

    private final ObjectMapper objectMapper = new JsonMapper();
    private final BuiltinToolRegistry builtinRegistry = new BuiltinToolRegistry(List.of());

    @Test
    void httpToolWithSpecialChars_actualNameIsSanitized() {
        SysTool tool = tool("http.order/query", "http", 1);
        RuntimeToolCallback callback = new RuntimeToolCallback(tool, objectMapper, builtinRegistry);

        // code 含 '/' → 实际注册名被清洗为 '_'
        assertEquals("http_order_query", callback.toolName());
        assertEquals("http.order/query", tool.getCode());
        assertTrue(callback.isRequireConfirm());
    }

    @Test
    void confirmFlagDrivesNeedConfirm() {
        assertTrue(tool("safe_code", "http", 1) != null);
        SysTool on = tool("safe_code", "http", 1);
        SysTool off = tool("safe_code", "http", 0);
        assertTrue(new RuntimeToolCallback(on, objectMapper, builtinRegistry).isRequireConfirm());
        assertEquals(false, new RuntimeToolCallback(off, objectMapper, builtinRegistry).isRequireConfirm());
    }

    private SysTool tool(String code, String type, int requireConfirm) {
        SysTool tool = SysTool.builder()
                .code(code)
                .name(code)
                .toolType(type)
                .endpoint("https://example.com/invoke")
                .configJson("{\"paramsSchema\":{\"type\":\"object\",\"properties\":{}}}")
                .requireConfirm(requireConfirm)
                .build();
        return tool;
    }
}
