package com.byebye0316.core.notification.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.core.notification.dto.Notification;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.core.notification.service.SysNotificationService;
import com.byebye0316.core.tenant.service.SysTenantService;
import com.byebye0316.common.utils.JwtUtil;
import com.byebye0316.core.notification.sse.NotificationSseRegistry;
import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "通知中心", description = "站内通知查询、已读与 SSE 实时推送")
@RestController
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final SysNotificationService sysNotificationService;
    private final NotificationSseRegistry sseRegistry;
    private final JwtUtil jwtUtil;
    private final AppUserService appUserService;
    private final SysTenantService sysTenantService;

    @Operation(summary = "我的通知分页", description = "readFlag 传 0 查未读、1 查已读、空查全部")
    @GetMapping("/page")
    public Result<IPage<Notification.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject Notification.Query query) {
        return Result.ok(sysNotificationService.pageMine(page, query));
    }

    @Operation(summary = "未读数量")
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.ok(sysNotificationService.unreadCount());
    }

    @Operation(summary = "标记已读")
    @PutMapping("/{id}/read")
    public Result<Boolean> read(@Parameter(description = "通知ID") @PathVariable String id) {
        return Result.ok(sysNotificationService.markRead(id));
    }

    @Operation(summary = "全部已读")
    @PutMapping("/read-all")
    public Result<Boolean> readAll() {
        return Result.ok(sysNotificationService.markAllRead());
    }

    @Operation(summary = "通知实时流（SSE）", description = "EventSource 无法携带请求头，token 经查询参数传递并在此校验")
    @GetMapping("/stream")
    public SseEmitter stream(@Parameter(description = "JWT") @RequestParam String token) {
        String userId;
        try {
            userId = jwtUtil.getUserIdFromToken(token);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "令牌无效或已过期");
        }
        AppUser user = appUserService.getById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new CustomerExpection(ErrorCode.USER_DISABLED);
        }
        if (StringUtils.hasText(user.getTenantId())
                && !sysTenantService.isEnabled(user.getTenantId())) {
            throw new CustomerExpection(ErrorCode.USER_DISABLED, "所属租户已停用");
        }
        return sseRegistry.register(user.getId());
    }
}
