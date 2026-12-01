package com.byebye0316.business.receipt.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.business.receipt.dto.AppReceiptDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.common.result.Result;
import com.byebye0316.business.receipt.persist.service.AppReceiptService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "菜谱", description = "菜谱管理")
@RequestMapping("/receipt")
@RequiredArgsConstructor
public class ReceiptController {

    private final AppReceiptService appReceiptService;

    @Operation(summary = "分页查询", description = "按条件分页查询菜谱列表")
    @GetMapping
    public Result<IPage<AppReceiptDto.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute AppReceiptDto.Query query) {
        return Result.ok(appReceiptService.page(page, query));
    }

    @Operation(summary = "详情", description = "根据菜谱ID查询详情")
    @GetMapping("/{id}")
    public Result<AppReceiptDto.VO> detail(@Parameter(description = "菜谱ID") @PathVariable String id) {
        return Result.ok(appReceiptService.detail(id));
    }

    @Operation(summary = "新增", description = "新增菜谱")
    @PostMapping
    public Result<String> create(@Valid @RequestBody AppReceiptDto.CreateRequest request) {
        SecurityUtil.requirePerms("system:receipt:create");
        return Result.ok(appReceiptService.create(request));
    }

    @Operation(summary = "修改", description = "根据菜谱ID修改菜谱")
    @PutMapping("/{id}")
    public Result<Boolean> update(
            @Parameter(description = "菜谱ID") @PathVariable String id,
            @Valid @RequestBody AppReceiptDto.UpdateRequest request) {
        SecurityUtil.requirePerms("system:receipt:edit");
        return Result.ok(appReceiptService.update(id, request));
    }

    @Operation(summary = "删除", description = "根据菜谱ID删除菜谱")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@Parameter(description = "菜谱ID") @PathVariable String id) {
        SecurityUtil.requirePerms("system:receipt:remove");
        return Result.ok(appReceiptService.delete(id));
    }

    @Operation(summary = "当前用户菜谱分页（兼容）", description = "兼容旧入口的分页查询")
    @GetMapping("/list")
    public Result<IPage<AppReceiptDto.VO>> getAllReceipt(
            @ParameterObject @Valid @ModelAttribute PageRequest page) {
        return Result.ok(appReceiptService.getAllReceipt(page));
    }
}
