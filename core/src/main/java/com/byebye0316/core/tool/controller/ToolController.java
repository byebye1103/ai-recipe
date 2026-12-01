package com.byebye0316.core.tool.controller;

import com.byebye0316.core.tool.dto.Tool;
import com.byebye0316.core.tool.entity.SysTool;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.tool.service.SysToolService;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AI 工具", description = "工具配置、租户分配与角色授权")
@RestController
@RequestMapping("/tool")
@RequiredArgsConstructor
public class ToolController {

    private final SysToolService sysToolService;

    @Operation(summary = "全部工具", description = "工具管理页使用，按关键字/状态过滤")
    @GetMapping("/list")
    public Result<List<Tool.VO>> list(@Valid @ModelAttribute Tool.Query query) {
        return Result.ok(sysToolService.list(query));
    }

    @Operation(summary = "可授权工具", description = "角色授权弹窗候选：平台身份全部启用工具，租户用户为本租户已分配工具")
    @GetMapping("/assignable")
    public Result<List<SysTool>> assignable() {
        return Result.ok(sysToolService.assignableTools());
    }

    @Operation(summary = "当前用户可用工具", description = "运行时下发：角色授权 ∩ 租户分配，均为启用状态")
    @GetMapping("/available")
    public Result<List<SysTool>> available() {
        return Result.ok(sysToolService.availableOfUser(CurrentUser.getUserId()));
    }

    @Operation(summary = "租户已分配工具", description = "返回租户被分配的工具ID列表，超管分配页回显使用")
    @GetMapping("/tenant/{tenantId}")
    public Result<List<String>> tenantTools(@Parameter(description = "租户ID") @PathVariable String tenantId) {
        return Result.ok(sysToolService.tenantToolIds(tenantId));
    }

    @Operation(summary = "分配工具给租户", description = "超管全量替换租户的工具分配")
    @PutMapping("/tenant/{tenantId}")
    public Result<Boolean> assignTenant(
            @Parameter(description = "租户ID") @PathVariable String tenantId,
            @RequestBody List<String> toolIds) {
        SecurityUtil.requirePerms("system:tool:assign");
        sysToolService.assignTenantTools(tenantId, toolIds);
        return Result.ok(true);
    }

    @Operation(summary = "新增工具")
    @PostMapping
    public Result<String> create(@Valid @RequestBody Tool.CreateRequest request) {
        SecurityUtil.requirePerms("system:tool:create");
        return Result.ok(sysToolService.create(request));
    }

    @Operation(summary = "修改工具")
    @PutMapping("/{id}")
    public Result<Boolean> update(
            @Parameter(description = "工具ID") @PathVariable String id,
            @Valid @RequestBody Tool.UpdateRequest request) {
        SecurityUtil.requirePerms("system:tool:edit");
        return Result.ok(sysToolService.update(id, request));
    }

    @Operation(summary = "删除工具", description = "级联清空租户分配与角色授权")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@Parameter(description = "工具ID") @PathVariable String id) {
        SecurityUtil.requirePerms("system:tool:remove");
        return Result.ok(sysToolService.remove(id));
    }
}
