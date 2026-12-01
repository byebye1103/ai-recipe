package com.byebye0316.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * app_user 表相关的 DTO / VO 聚合。
 * 规范：一张表一个 holder 类，内部用 record 定义请求与响应对象。
 */
public class User {

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") @Size(min = 4, max = 64, message = "用户名长度需在 4-64 之间") String username,
            @NotBlank(message = "密码不能为空") @Size(min = 4, max = 64, message = "密码长度需在 4-64 之间") String password,
            String captchaId,
            String captchaCode
    ) {
    }

    /** 图形验证码响应：图片为 base64 data URL。 */
    public record CaptchaVo(String captchaId, String image) {
    }

    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空") @Size(min = 4, max = 64, message = "用户名长度需在 4-64 之间") String username,
            @NotBlank(message = "密码不能为空") @Size(min = 4, max = 64, message = "密码长度需在 4-64 之间") String password,
            @Schema(nullable = true, description = "邀请码，留空归属默认租户") String inviteCode
    ) {
    }

    public record CreateRequest(
            @NotBlank(message = "用户名不能为空") @Size(min = 4, max = 64, message = "用户名长度需在 4-64 之间") String username,
            @NotBlank(message = "密码不能为空") @Size(min = 4, max = 64, message = "密码长度需在 4-64 之间") String password,
            String nickname,
            String avatarUrl,
            String email,
            String phone,
            @Schema(defaultValue = "1") Integer status,
            @Schema(nullable = true, description = "所属租户ID，平台超管可指定") String tenantId,
            @Schema(nullable = true, description = "角色ID列表") java.util.List<String> roleIds
    ) {
    }

    public record UpdateRequest(
            String nickname,
            String avatarUrl,
            String email,
            String phone,
            Integer status,
            @Schema(nullable = true, description = "所属租户ID，仅平台超管可修改") String tenantId,
            @Schema(nullable = true, description = "角色ID列表，传空数组清空绑定") java.util.List<String> roleIds
    ) {
    }

    public record Query(String keyword, Integer status, String tenantId) {
    }

    /** 不返回 passwordHash。 */
    public record VO(
            String id,
            @Schema(nullable = true) String tenantId,
            @Schema(nullable = true) String tenantName,
            String username,
            String nickname,
            @Schema(nullable = true) String avatarUrl,
            @Schema(nullable = true) String email,
            @Schema(nullable = true) String phone,
            Integer status,
            @Schema(description = "绑定的角色ID列表") java.util.List<String> roleIds,
            @Schema(description = "绑定的角色名称列表") java.util.List<String> roleNames,
            @Schema(nullable = true) LocalDateTime lastLoginTime,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified
    ) {
    }

    /** 当前登录用户上下文：供前端判断租户归属与平台身份。 */
    public record ProfileVo(
            String id,
            String username,
            String nickname,
            @Schema(nullable = true) String tenantId,
            @Schema(nullable = true) String tenantName,
            boolean platformAdmin,
            @Schema(description = "角色编码列表") java.util.List<String> roles,
            @Schema(description = "权限标识列表，如 system:user:remove") java.util.List<String> perms
    ) {
    }
}
