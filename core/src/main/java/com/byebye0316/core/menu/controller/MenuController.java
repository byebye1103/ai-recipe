package com.byebye0316.core.menu.controller;

import com.byebye0316.core.menu.entity.AppMenu;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.menu.service.AppMenuService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "系统菜单", description = "动态菜单配置与下发")
@RestController
@RequestMapping("/menu")
@RequiredArgsConstructor
public class MenuController {

    private final AppMenuService appMenuService;

    @Operation(summary = "当前用户可见菜单", description = "前端登录后拉取，用于生成导航和动态路由")
    @GetMapping("/nav")
    public Result<List<AppMenu>> nav() {
        return Result.ok(appMenuService.nav());
    }

    @Operation(summary = "全部菜单", description = "菜单管理页与角色授权树使用；可见性由菜单授权控制，写操作另有护栏")
    @GetMapping("/list")
    public Result<List<AppMenu>> list() {
        return Result.ok(appMenuService.all());
    }

    @Operation(summary = "新增菜单")
    @PostMapping
    public Result<AppMenu> create(@RequestBody AppMenu body) {
        SecurityUtil.requirePerms("system:menu:create");
        return Result.ok(appMenuService.create(
                body.getName(), body.getPath(), body.getIcon(), body.getComponent(),
                body.getMenuType(), body.getPerms(), body.getParentId(),
                body.getSortNo(), body.getVisible(), body.getStatus(),
                body.getRouteMeta()
        ));
    }

    @Operation(summary = "修改菜单")
    @PutMapping("/{id}")
    public Result<AppMenu> update(@PathVariable String id, @RequestBody AppMenu body) {
        SecurityUtil.requirePerms("system:menu:edit");
        return Result.ok(appMenuService.update(
                id, body.getName(), body.getPath(), body.getIcon(), body.getComponent(),
                body.getMenuType(), body.getPerms(), body.getParentId(),
                body.getSortNo(), body.getVisible(), body.getStatus(),
                body.getRouteMeta()
        ));
    }

    @Operation(summary = "删除菜单")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable String id) {
        SecurityUtil.requirePerms("system:menu:remove");
        return Result.ok(appMenuService.removeMenu(id));
    }
}
