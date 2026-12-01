package com.byebye0316.core.dict.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.core.dict.dto.DictDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.dict.entity.SysDict;
import com.byebye0316.core.dict.entity.SysDictType;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.dict.service.SysDictService;
import com.byebye0316.core.dict.service.SysDictTypeService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统字典：管理页 CRUD，业务页按类型获取选项
 */
@Tag(name = "系统字典", description = "状态、类型等下拉选项的后端配置")
@RestController
@RequestMapping("/dict")
@RequiredArgsConstructor
public class DictController {

    private final SysDictService sysDictService;
    private final SysDictTypeService sysDictTypeService;

    @Operation(summary = "分页查询字典类型")
    @GetMapping("/type")
    public Result<IPage<SysDictType>> typePage(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute DictDto.TypeQuery query) {
        return Result.ok(sysDictTypeService.page(page, query));
    }

    @Operation(summary = "字典类型列表")
    @GetMapping("/type/list")
    public Result<List<SysDictType>> typeList() {
        return Result.ok(sysDictTypeService.all());
    }

    @Operation(summary = "字典类型详情")
    @GetMapping("/type/{id}")
    public Result<SysDictType> typeDetail(@PathVariable String id) {
        return Result.ok(sysDictTypeService.getById(id));
    }

    @Operation(summary = "字典类型下的全部字典项")
    @GetMapping("/type/{id}/items")
    public Result<List<SysDict>> typeItems(@PathVariable String id) {
        return Result.ok(sysDictTypeService.items(id));
    }

    @Operation(summary = "新增字典类型")
    @PostMapping("/type")
    public Result<SysDictType> typeCreate(@Valid @RequestBody SysDictType body) {
        SecurityUtil.requirePerms("system:dict:create");
        return Result.ok(sysDictTypeService.create(body));
    }

    @Operation(summary = "修改字典类型")
    @PutMapping("/type/{id}")
    public Result<SysDictType> typeUpdate(@PathVariable String id, @Valid @RequestBody SysDictType body) {
        SecurityUtil.requirePerms("system:dict:edit");
        return Result.ok(sysDictTypeService.update(id, body));
    }

    @Operation(summary = "删除字典类型")
    @DeleteMapping("/type/{id}")
    public Result<Boolean> typeDelete(@PathVariable String id) {
        SecurityUtil.requirePerms("system:dict:remove");
        return Result.ok(sysDictTypeService.delete(id));
    }

    @Operation(summary = "分页查询字典项")
    @GetMapping
    public Result<IPage<SysDict>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute DictDto.Query query) {
        return Result.ok(sysDictService.page(page, query));
    }

    @Operation(summary = "按类型批量获取启用选项")
    @GetMapping("/options")
    public Result<Map<String, List<DictDto.Option>>> options(@RequestParam List<String> types) {
        return Result.ok(sysDictService.options(types));
    }

    @Operation(summary = "获取已启用的字典类型")
    @GetMapping("/types")
    public Result<List<String>> types() {
        return Result.ok(sysDictService.types());
    }

    @Operation(summary = "字典项详情")
    @GetMapping("/{id}")
    public Result<SysDict> detail(@PathVariable String id) {
        return Result.ok(sysDictService.getById(id));
    }

    @Operation(summary = "新增字典项")
    @PostMapping
    public Result<SysDict> create(@Valid @RequestBody SysDict body) {
        SecurityUtil.requirePerms("system:dict:create");
        return Result.ok(sysDictService.create(body));
    }

    @Operation(summary = "修改字典项")
    @PutMapping("/{id}")
    public Result<SysDict> update(@PathVariable String id, @Valid @RequestBody SysDict body) {
        SecurityUtil.requirePerms("system:dict:edit");
        return Result.ok(sysDictService.update(id, body));
    }

    @Operation(summary = "删除字典项")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable String id) {
        SecurityUtil.requirePerms("system:dict:remove");
        return Result.ok(sysDictService.delete(id));
    }
}
