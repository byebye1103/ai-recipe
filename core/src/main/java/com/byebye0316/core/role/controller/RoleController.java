package com.byebye0316.core.role.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.role.dto.Role;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.core.role.entity.SysRole;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.tool.service.SysToolService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "角色管理", description = "RBAC 角色、菜单授权与用户绑定")
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    private final SysRoleService sysRoleService;
    private final SysToolService sysToolService;
    private final AppUserService appUserService;

    @Operation(summary = "角色分页", description = "按名称/编码关键词分页查询角色")
    @GetMapping
    public Result<IPage<Role.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute Role.Query query) {
        return Result.ok(sysRoleService.page(page, query));
    }

    @Operation(summary = "启用角色列表", description = "用户表单绑定角色时下拉使用")
    @GetMapping("/list")
    public Result<List<SysRole>> list() {
        return Result.ok(sysRoleService.listEnabled());
    }

    @Operation(summary = "按租户查询角色", description = "平台超管从租户维度管理角色授权，租户用户不可调用")
    @GetMapping("/by-tenant/{tenantId}")
    public Result<List<Role.VO>> byTenant(@Parameter(description = "租户ID") @PathVariable String tenantId) {
        return Result.ok(sysRoleService.listByTenant(tenantId));
    }

    @Operation(summary = "可分配菜单", description = "角色授权弹窗候选菜单：平台身份全部，租户用户为自身已授权菜单")
    @GetMapping("/assignable-menus")
    public Result<List<com.byebye0316.core.menu.entity.AppMenu>> assignableMenus() {
        return Result.ok(sysRoleService.assignableMenus());
    }

    @Operation(summary = "候选用户列表", description = "分配用户穿梭框左侧启用人员；平台身份可按租户过滤，租户用户由租户拦截器限定本租户")
    @GetMapping("/candidate-users")
    public Result<List<Role.CandidateUser>> candidateUsers(
            @Parameter(description = "租户ID，平台身份按租户过滤候选用户")
            @RequestParam(required = false) String tenantId) {
        var query = appUserService.lambdaQuery().eq(AppUser::getStatus, 1);
        // 租户用户：租户拦截器已限定本租户，忽略传入参数；平台身份：按指定租户过滤
        if (!TenantContextHolder.isPresent() && StringUtils.hasText(tenantId)) {
            query.eq(AppUser::getTenantId, tenantId);
        }
        return Result.ok(query.orderByAsc(AppUser::getUsername)
                             .list()
                             .stream()
                             .map(u -> new Role.CandidateUser(u.getId(), u.getUsername(), u.getNickname()))
                             .toList());
    }

    @Operation(summary = "角色详情", description = "含已授权菜单ID列表")
    @GetMapping("/{id}")
    public Result<Role.VO> detail(@Parameter(description = "角色ID") @PathVariable String id) {
        return Result.ok(sysRoleService.detail(id));
    }

    @Operation(summary = "新增角色", description = "创建角色并可同时授权菜单")
    @PostMapping
    public Result<String> create(@Valid @RequestBody Role.CreateRequest request) {
        SecurityUtil.requirePerms("system:role:create");
        return Result.ok(sysRoleService.create(request));
    }

    @Operation(summary = "修改角色", description = "修改角色信息；menuIds 传 null 不动授权")
    @PutMapping("/{id}")
    public Result<Boolean> update(
            @Parameter(description = "角色ID") @PathVariable String id,
            @Valid @RequestBody Role.UpdateRequest request) {
        SecurityUtil.requirePerms("system:role:edit");
        return Result.ok(sysRoleService.update(id, request));
    }

    @Operation(summary = "删除角色", description = "内置超管角色不可删；级联解绑用户与菜单授权")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@Parameter(description = "角色ID") @PathVariable String id) {
        SecurityUtil.requirePerms("system:role:remove");
        return Result.ok(sysRoleService.delete(id));
    }

    @Operation(summary = "角色用户列表", description = "绑定到该角色的用户ID列表")
    @GetMapping("/{id}/users")
    public Result<List<String>> users(@Parameter(description = "角色ID") @PathVariable String id) {
        return Result.ok(sysRoleService.userIdsOfRole(id));
    }

    @Operation(summary = "分配用户", description = "全量替换该角色的绑定用户")
    @PutMapping("/{id}/users")
    public Result<Boolean> assignUsers(
            @Parameter(description = "角色ID") @PathVariable String id,
            @RequestBody List<String> userIds) {
        SecurityUtil.requirePerms("system:role:grant");
        sysRoleService.assignUsers(id, userIds);
        return Result.ok(true);
    }

    @Operation(summary = "授权菜单", description = "全量替换该角色的菜单授权")
    @PutMapping("/{id}/menus")
    public Result<Boolean> assignMenus(
            @Parameter(description = "角色ID") @PathVariable String id,
            @RequestBody List<String> menuIds) {
        SecurityUtil.requirePerms("system:role:grant");
        sysRoleService.assignMenus(id, menuIds);
        return Result.ok(true);
    }

    @Operation(summary = "角色已授权工具", description = "返回该角色绑定的工具ID列表")
    @GetMapping("/{id}/tools")
    public Result<List<String>> tools(@Parameter(description = "角色ID") @PathVariable String id) {
        return Result.ok(sysToolService.roleToolIds(id));
    }

    @Operation(summary = "授权工具", description = "全量替换该角色的工具授权；租户用户不得超过本租户已分配工具")
    @PutMapping("/{id}/tools")
    public Result<Boolean> assignTools(
            @Parameter(description = "角色ID") @PathVariable String id,
            @RequestBody List<String> toolIds) {
        SecurityUtil.requirePerms("system:role:grant");
        sysToolService.assignRoleTools(id, toolIds);
        return Result.ok(true);
    }
}
