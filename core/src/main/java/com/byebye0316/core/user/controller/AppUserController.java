package com.byebye0316.core.user.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.user.dto.User;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(
        name = "用户",
        description = "用户管理"
)
@RequestMapping("/user")
@RequiredArgsConstructor
public class AppUserController {

    private final AppUserService appUserService;

    @Operation(
            summary = "分页查询",
            description = "按条件分页查询用户列表"
    )
    @GetMapping
    public Result<IPage<User.VO>> page(
            @ParameterObject
            @Valid
            @ModelAttribute
            PageRequest page,
            @ParameterObject
            @Valid
            @ModelAttribute
            User.Query query) {
        return Result.ok(appUserService.page(
                page,
                query
                                            ));
    }

    @Operation(
            summary = "详情",
            description = "根据用户ID查询详情"
    )
    @GetMapping("/{id}")
    public Result<User.VO> detail(
            @Parameter(description = "用户ID")
            @PathVariable
            String id) {
        return Result.ok(appUserService.detail(id));
    }

    @Operation(
            summary = "新增",
            description = "新增用户"
    )
    @PostMapping
    public Result<String> create(
            @Valid
            @RequestBody
            User.CreateRequest request) {
        SecurityUtil.requirePerms("system:user:create");
        return Result.ok(appUserService.create(request));
    }

    @Operation(
            summary = "修改",
            description = "根据用户ID修改用户"
    )
    @PutMapping("/{id}")
    public Result<Boolean> update(
            @Parameter(description = "用户ID")
            @PathVariable
            String id,
            @Valid
            @RequestBody
            User.UpdateRequest request) {
        SecurityUtil.requirePerms("system:user:edit");
        return Result.ok(appUserService.update(
                id,
                request
                                              ));
    }

    @Operation(
            summary = "删除",
            description = "根据用户ID删除用户"
    )
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(
            @Parameter(description = "用户ID")
            @PathVariable
            String id) {
        SecurityUtil.requirePerms("system:user:remove");
        return Result.ok(appUserService.delete(id));
    }
}
