package com.byebye0316.core.quota.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.quota.dto.TokenQuota;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.quota.service.TokenQuotaService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

/**
 * Token 额度管理：超管管全部租户，租户管理员管本租户（租户拦截器隔离）。
 */
@RestController
@Tag(name = "Token 额度管理", description = "人员 token 额度与调整流水")
@RequestMapping("/quota")
@RequiredArgsConstructor
public class QuotaController {

    private final TokenQuotaService tokenQuotaService;

    @Operation(summary = "人员额度分页", description = "按租户/关键词分页查询用户额度；可见范围由租户上下文决定")
    @GetMapping
    public Result<IPage<TokenQuota.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute TokenQuota.Query query) {
        SecurityUtil.requirePerms("system:quota:list");
        return Result.ok(tokenQuotaService.page(page, query));
    }

    @Operation(summary = "调整额度", description = "增减用户额度并记录流水，超管或租户管理员可用")
    @PutMapping("/adjust")
    public Result<Boolean> adjust(@Valid @RequestBody TokenQuota.AdjustRequest request) {
        SecurityUtil.requirePerms("system:quota:adjust");
        tokenQuotaService.adjust(request);
        return Result.ok(true);
    }

    @Operation(summary = "额度调整流水", description = "按用户分页查询额度变动记录")
    @GetMapping("/logs")
    public Result<IPage<TokenQuota.LogVO>> logs(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @Parameter(description = "用户ID，可选") @RequestParam(required = false) String userId) {
        SecurityUtil.requirePerms("system:quota:list");
        return Result.ok(tokenQuotaService.logs(page, userId));
    }
}
