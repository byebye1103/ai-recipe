package com.byebye0316.business.receipt.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.dto.ReceiptFavoriteDto;
import com.byebye0316.common.result.Result;
import com.byebye0316.business.receipt.persist.service.ReceiptFavoriteService;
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
@Tag(name = "菜谱收藏", description = "菜谱收藏管理")
@RequestMapping("/receipt/favorite")
@RequiredArgsConstructor
public class ReceiptFavoriteController {

    private final ReceiptFavoriteService receiptFavoriteService;

    @Operation(summary = "分页查询", description = "按条件分页查询收藏列表")
    @GetMapping
    public Result<IPage<ReceiptFavoriteDto.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute ReceiptFavoriteDto.Query query) {
        return Result.ok(receiptFavoriteService.page(page, query));
    }

    @Operation(summary = "详情", description = "根据收藏ID查询详情")
    @GetMapping("/{id}")
    public Result<ReceiptFavoriteDto.VO> detail(@Parameter(description = "收藏ID") @PathVariable String id) {
        return Result.ok(receiptFavoriteService.detail(id));
    }

    @Operation(summary = "新增", description = "新增菜谱收藏")
    @PostMapping
    public Result<String> create(@Valid @RequestBody ReceiptFavoriteDto.CreateRequest request) {
        return Result.ok(receiptFavoriteService.create(request));
    }

    @Operation(summary = "修改", description = "根据收藏ID修改菜谱收藏")
    @PutMapping("/{id}")
    public Result<Boolean> update(
            @Parameter(description = "收藏ID") @PathVariable String id,
            @Valid @RequestBody ReceiptFavoriteDto.UpdateRequest request) {
        return Result.ok(receiptFavoriteService.update(id, request));
    }

    @Operation(summary = "删除", description = "根据收藏ID删除菜谱收藏")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@Parameter(description = "收藏ID") @PathVariable String id) {
        return Result.ok(receiptFavoriteService.delete(id));
    }
}
