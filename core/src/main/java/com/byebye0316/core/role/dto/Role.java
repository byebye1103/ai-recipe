package com.byebye0316.core.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * sys_role 表相关的 DTO / VO 聚合。
 * 规范：一张表一个 holder 类，内部用 record 定义请求与响应对象。
 */
public class Role {

    public record CreateRequest(
            @NotBlank(message = "角色名称不能为空") @Size(max = 64, message = "角色名称最长 64 字符") String roleName,
            @NotBlank(message = "角色编码不能为空") @Size(max = 64, message = "角色编码最长 64 字符") String roleCode,
            Integer sortNo,
            @Schema(defaultValue = "1") Integer status,
            String remark,
            @Schema(description = "授权菜单ID列表") List<String> menuIds
    ) {
    }

    public record UpdateRequest(
            String roleName,
            Integer sortNo,
            Integer status,
            String remark,
            @Schema(description = "授权菜单ID列表，传空数组清空授权") List<String> menuIds
    ) {
    }

    public record Query(String keyword, Integer status, String tenantId) {
    }

    /** 穿梭框候选用户：分配用户弹窗左侧全量人员 */
    public record CandidateUser(String id, String username, String nickname) {
    }

    public record VO(
            String id,
            @Schema(nullable = true) String tenantId,
            String roleName,
            String roleCode,
            Integer sortNo,
            Integer status,
            @Schema(nullable = true) String remark,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified,
            @Schema(description = "已授权菜单ID列表") List<String> menuIds,
            @Schema(description = "绑定用户数") Long userCount
    ) {
    }
}
