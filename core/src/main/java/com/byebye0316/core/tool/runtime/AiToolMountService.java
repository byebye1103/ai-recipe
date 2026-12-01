package com.byebye0316.core.tool.runtime;

import com.byebye0316.core.tool.entity.SysTool;
import com.byebye0316.core.tool.service.SysToolService;
import com.byebye0316.common.ai.tool.ConfirmRequest;
import com.byebye0316.common.ai.tool.builtin.BuiltinToolRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * 按用户权限装配可挂载到对话的运行时工具。
 * <p>权限链路与工具管理一致：角色授权 ∩ 租户分配（超管/平台用户全量），
 * 仅装载启用状态的工具。
 */
@Service
@RequiredArgsConstructor
public class AiToolMountService {

    private final SysToolService sysToolService;
    private final ObjectMapper objectMapper;
    private final BuiltinToolRegistry builtinToolRegistry;
    private final ConfirmRequest confirmRequest;

    /** 一次装配结果：可挂载的回调 + 其中需要二次确认的实际工具名 */
    public record MountedTools(List<ToolCallback> callbacks, List<String> confirmToolNames) {
    }

    /** 返回当前用户权限内可用的工具回调列表；无权限或全部停用时返回空列表 */
    public List<ToolCallback> callbacksOfUser(String userId) {
        return mountOfUser(userId).callbacks();
    }

    /**
     * 一次查询完成工具装配，并算出需要二次确认的工具名。
     * 确认名单用 {@link RuntimeToolCallback#toolName()}（实际注册名）而非 sys_tool.code，
     * 保证 builtin/http/mcp 三类工具都能被 HITL 精确匹配。
     * <p>确认来源二选一命中即可：sys_tool.require_confirm=1（管理页勾选），
     * 或 ai.confirm.tools 全局兜底（按 code 匹配，用于运维临时强制）。
     */
    public MountedTools mountOfUser(String userId) {
        List<SysTool> tools = sysToolService.availableOfUser(userId);
        List<ToolCallback> callbacks = new ArrayList<>(tools.size());
        List<String> confirmToolNames = new ArrayList<>();
        for (SysTool tool : tools) {
            RuntimeToolCallback callback = new RuntimeToolCallback(tool, objectMapper, builtinToolRegistry);
            callbacks.add(callback);
            if (callback.isRequireConfirm() || confirmRequest.getTools().contains(tool.getCode())) {
                confirmToolNames.add(callback.toolName());
            }
        }
        return new MountedTools(List.copyOf(callbacks), List.copyOf(confirmToolNames));
    }
}
