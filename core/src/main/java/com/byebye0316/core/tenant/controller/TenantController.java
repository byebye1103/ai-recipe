package com.byebye0316.core.tenant.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.tenant.dto.Tenant;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.tenant.service.SysTenantService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

/**
 * 租户管理：平台超管专属（tenant_id 为空的平台用户）。
 * 租户自身仅通过「租户设置」维护本租户邀请码。
 */
@RestController
@Tag(name = "租户管理", description = "平台超管管理租户")
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantController {

    private final SysTenantService sysTenantService;

    @Operation(summary = "全部租户", description = "用户表单选择归属租户使用（前端按平台身份显隐）")
    @GetMapping("/list")
    public Result<java.util.List<Tenant.VO>> list() {
        return Result.ok(sysTenantService.page(
                new PageRequest(100L, 1L), new Tenant.Query(null, null)).getRecords());
    }

    @Operation(summary = "可见租户", description = "用户页左侧租户树：超管全部启用租户，租户用户仅自身")
    @GetMapping("/visible")
    public Result<java.util.List<Tenant.VO>> visible() {
        return Result.ok(sysTenantService.visibleTenants());
    }

    @Operation(summary = "分页查询", description = "按名称/编码关键词分页查询租户；可见性由菜单授权控制")
    @GetMapping
    public Result<IPage<Tenant.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute Tenant.Query query) {
        return Result.ok(sysTenantService.page(page, query));
    }

    @Operation(summary = "详情")
    @GetMapping("/{id}")
    public Result<Tenant.VO> detail(@Parameter(description = "租户ID") @PathVariable String id) {
        return Result.ok(sysTenantService.detail(id));
    }

    @Operation(summary = "新增", description = "新建租户，编码全局唯一")
    @PostMapping
    public Result<String> create(@Valid @RequestBody Tenant.CreateRequest request) {
        SecurityUtil.requirePerms("system:tenant:create");
        return Result.ok(sysTenantService.create(request));
    }

    @Operation(summary = "修改", description = "修改租户基础信息或启停状态")
    @PutMapping("/{id}")
    public Result<Boolean> update(
            @Parameter(description = "租户ID") @PathVariable String id,
            @Valid @RequestBody Tenant.UpdateRequest request) {
        SecurityUtil.requirePerms("system:tenant:edit");
        return Result.ok(sysTenantService.update(id, request));
    }

    @Operation(summary = "删除", description = "逻辑删除租户；内置默认租户不可删")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@Parameter(description = "租户ID") @PathVariable String id) {
        SecurityUtil.requirePerms("system:tenant:remove");
        return Result.ok(sysTenantService.delete(id));
    }

    @Operation(summary = "本租户设置", description = "读取本租户邀请码等信息")
    @GetMapping("/setting")
    public Result<Tenant.SettingVO> setting() {
        return Result.ok(sysTenantService.setting(TenantContextHolder.get()));
    }

    @Operation(summary = "维护本租户邀请码", description = "留空清空邀请码")
    @PutMapping("/setting/invite-code")
    public Result<Boolean> updateInviteCode(@Valid @RequestBody Tenant.InviteCodeRequest request) {
        SecurityUtil.requirePerms("system:tenant:invite");
        return Result.ok(sysTenantService.updateInviteCode(TenantContextHolder.get(), request.inviteCode()));
    }

    @Operation(summary = "校验邀请码", description = "注册页输入邀请码时校验有效性")
    @GetMapping("/invite/{code}")
    public Result<Tenant.SettingVO> checkInvite(@Parameter(description = "邀请码") @PathVariable String code) {
        var tenant = sysTenantService.requireByInviteCode(code);
        return Result.ok(new Tenant.SettingVO(
                tenant.getId(), tenant.getTenantName(), tenant.getTenantCode(), tenant.getInviteCode()));
    }
}
