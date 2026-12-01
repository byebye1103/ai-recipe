package com.byebye0316.core.tool.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * sys_tool / sys_tenant_tool / sys_role_tool 相关的 DTO / VO 聚合。
 * 规范：一张表一个 holder 类，内部用 record 定义请求与响应对象。
 */
public class Tool {

    public record CreateRequest(
            @NotBlank(message = "工具编码不能为空") @Size(max = 64, message = "工具编码最长 64 字符") String code,
            @NotBlank(message = "工具名称不能为空") @Size(max = 64, message = "工具名称最长 64 字符") String name,
            @Size(max = 500, message = "工具描述最长 500 字符") String description,
            @Schema(description = "工具类型：builtin 内置，http 接口，mcp 服务") String toolType,
            @Size(max = 512, message = "调用端点最长 512 字符") String endpoint,
            @Schema(description = "扩展配置 JSON 字符串") String configJson,
            Integer sortNo,
            @Schema(defaultValue = "1") Integer status,
            @Schema(description = "是否需要二次确认：0否，1是", defaultValue = "0") Integer requireConfirm
    ) {
    }

    public record UpdateRequest(
            @NotBlank(message = "工具名称不能为空") @Size(max = 64, message = "工具名称最长 64 字符") String name,
            @Size(max = 500, message = "工具描述最长 500 字符") String description,
            String toolType,
            @Size(max = 512, message = "调用端点最长 512 字符") String endpoint,
            @Schema(description = "扩展配置 JSON 字符串") String configJson,
            Integer sortNo,
            Integer status,
            @Schema(description = "是否需要二次确认：0否，1是") Integer requireConfirm
    ) {
    }

    public record Query(String keyword, Integer status) {
    }

    public record VO(
            String id,
            String code,
            String name,
            @Schema(nullable = true) String description,
            String toolType,
            @Schema(nullable = true) String endpoint,
            @Schema(nullable = true) String configJson,
            Integer sortNo,
            Integer status,
            @Schema(description = "是否需要二次确认：0否，1是") Integer requireConfirm,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }
}
