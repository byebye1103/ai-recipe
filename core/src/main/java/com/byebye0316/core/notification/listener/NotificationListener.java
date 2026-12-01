package com.byebye0316.core.notification.listener;

import com.byebye0316.core.notification.entity.SysNotification;
import com.byebye0316.core.notification.event.NotificationEvent;
import com.byebye0316.core.notification.service.SysNotificationService;
import com.byebye0316.core.notification.sse.NotificationSseRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 通知事件监听器：落库 + SSE 实时推送。
 *
 * <p>业务动作（用户创建等）只负责发布 NotificationEvent，
 * 这里统一异步处理，不阻塞业务主流程。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysNotificationService sysNotificationService;
    private final NotificationSseRegistry sseRegistry;

    @Async("notificationExecutor")
    @EventListener
    public void onNotificationEvent(NotificationEvent event) {
        try {
            if (event.userIds() == null || event.userIds().isEmpty()) {
                return;
            }
            var records = sysNotificationService.saveFromEvent(event);
            for (SysNotification record : records) {
                sseRegistry.push(record.getUserId(), toPayload(record));
            }
        } catch (Exception exception) {
            log.error("Handle notification event failed", exception);
        }
    }

    /** SSE 推送载荷：字段与前端 VO 对齐。 */
    private Map<String, Object> toPayload(SysNotification record) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", record.getId());
        payload.put("title", record.getTitle());
        payload.put("content", record.getContent());
        payload.put("notifyType", record.getNotifyType());
        payload.put("bizType", record.getBizType());
        payload.put("bizId", record.getBizId());
        payload.put("readFlag", record.getReadFlag());
        payload.put("gmtCreate", TIME_FORMATTER.format(record.getGmtCreate()));
        return payload;
    }
}
