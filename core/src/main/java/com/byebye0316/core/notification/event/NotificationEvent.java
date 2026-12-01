package com.byebye0316.core.notification.event;

import java.util.List;

/**
 * 站内通知事件：业务动作发布，监听器负责落库并通过 SSE 实时推送。
 *
 * <p>触发机制：任意业务代码在事务内/后 publish 本事件即可，通知的持久化与推送
 * 统一由 NotificationEventListener 异步处理，不阻塞业务主流程。</p>
 *
 * @param tenantId  通知归属租户（跟随触发者上下文）
 * @param userIds   接收用户ID列表
 * @param title     通知标题
 * @param content   通知内容
 * @param notifyType 通知类型：INFO/SUCCESS/WARNING
 * @param bizType   业务类型：USER/SYSTEM
 * @param bizId     业务记录ID
 */
public record NotificationEvent(
        String tenantId,
        List<String> userIds,
        String title,
        String content,
        String notifyType,
        String bizType,
        String bizId
) {

    public static NotificationEvent info(String tenantId, List<String> userIds, String title,
                                         String content, String bizType, String bizId) {
        return new NotificationEvent(tenantId, userIds, title, content, "INFO", bizType, bizId);
    }

    public static NotificationEvent success(String tenantId, List<String> userIds, String title,
                                            String content, String bizType, String bizId) {
        return new NotificationEvent(tenantId, userIds, title, content, "SUCCESS", bizType, bizId);
    }
}
