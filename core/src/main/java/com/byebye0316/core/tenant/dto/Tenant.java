package com.byebye0316.core.tenant.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * sys_tenant 表相关的 DTO / VO 聚合。
 * 规范：一张表一个 holder 类，内部用 record 定义请求与响应对象。
 */
public class Tenant {

    public record CreateRequest(
            @NotBlank(message = "租户名称不能为空") @Size(max = 64, message = "租户名称最长 64 字符") String tenantName,
            @NotBlank(message = "租户编码不能为空") @Size(max = 32, message = "租户编码最长 32 字符") String tenantCode,
            String contactPerson,
            String contactPhone,
            @Schema(defaultValue = "1") Integer status,
            String remark,
            @Schema(nullable = true, description = "注册邀请码，留空自动生成") String inviteCode
    ) {
    }

    public record UpdateRequest(
            String tenantName,
            String contactPerson,
            String contactPhone,
            Integer status,
            String remark,
            @Schema(nullable = true, description = "注册邀请码，留空清空") String inviteCode
    ) {
    }

    /** 租户维护本租户邀请码。 */
    public record InviteCodeRequest(String inviteCode) {
    }

    public record Query(String keyword, Integer status) {
    }

    public record VO(
            String id,
            String tenantName,
            String tenantCode,
            @Schema(nullable = true) String contactPerson,
            @Schema(nullable = true) String contactPhone,
            @Schema(nullable = true) String inviteCode,
            Integer status,
            @Schema(nullable = true) String remark,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }

    /** 当前租户设置：读取/维护本租户邀请码。 */
    public record SettingVO(
            String id,
            String tenantName,
            String tenantCode,
            @Schema(nullable = true) String inviteCode
    ) {
    }
}
