package com.byebye0316.core.tool.runtime;

import com.byebye0316.core.tool.entity.SysTool;
import com.byebye0316.core.tool.mapper.SysToolMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.byebye0316.common.ai.tool.builtin.BuiltinToolRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 启动时把内置工具（@Tool 注解方法）自动同步入库 sys_tool：
 * <ul>
 *   <li>编码不存在 → 新增（type=builtin，启用，名称暂用编码，管理页可改）</li>
 *   <li>已存在 → 仅同步描述（@Tool 描述为权威来源），名称/状态/排序等管理配置不覆盖</li>
 *   <li>代码中已移除的内置工具 → 数据库记录保留但自动停用，避免挂载后无执行器</li>
 * </ul>
 * 租户分配与角色授权仍需在管理页显式操作，不做自动授权。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BuiltinToolSyncer implements ApplicationRunner {

    private static final String TYPE_BUILTIN = "builtin";

    private final BuiltinToolRegistry builtinToolRegistry;
    private final SysToolMapper sysToolMapper;

    @Override
    public void run(ApplicationArguments args) {
        List<ToolCallback> callbacks = builtinToolRegistry.all();
        int sortNo = 100;
        for (ToolCallback callback : callbacks) {
            try {
                ToolDefinition definition = callback.getToolDefinition();
                sync(definition, sortNo);
                sortNo += 10;
            } catch (Exception exception) {
                log.warn("内置工具同步失败：{}", callback.getToolDefinition().name(), exception);
            }
        }
        deactivateOrphans(callbacks);
    }

    private void sync(ToolDefinition definition, int sortNo) {
        SysTool exists = sysToolMapper.selectOne(
                Wrappers.<SysTool>lambdaQuery().eq(SysTool::getCode, definition.name()));
        if (exists == null) {
            SysTool tool = SysTool.builder()
                    .code(definition.name())
                    .name(definition.name())
                    .description(definition.description())
                    .toolType(TYPE_BUILTIN)
                    .sortNo(sortNo)
                    .status(1)
                    .build();
            sysToolMapper.insert(tool);
            log.info("内置工具已自动入库：{}", definition.name());
            return;
        }
        // 管理员可改名称/状态/排序；描述以代码为准
        if (StringUtils.hasText(definition.description())
                && !definition.description().equals(exists.getDescription())) {
            exists.setDescription(definition.description());
            sysToolMapper.updateById(exists);
            log.info("内置工具描述已同步：{}", definition.name());
        }
    }

    /** @Tool 方法已从代码移除的内置工具自动停用，挂载链路立即失效 */
    private void deactivateOrphans(List<ToolCallback> callbacks) {
        List<String> activeCodes = callbacks.stream()
                .map(callback -> callback.getToolDefinition().name())
                .toList();
        List<SysTool> builtinRows = sysToolMapper.selectList(
                Wrappers.<SysTool>lambdaQuery().eq(SysTool::getToolType, TYPE_BUILTIN));
        for (SysTool row : builtinRows) {
            if (!activeCodes.contains(row.getCode()) && row.getStatus() != null && row.getStatus() == 1) {
                row.setStatus(0);
                sysToolMapper.updateById(row);
                log.info("内置工具已从代码移除，自动停用：{}", row.getCode());
            }
        }
    }
}
