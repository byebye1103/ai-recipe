package com.byebye0316.core.notification.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.core.notification.dto.Notification;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.notification.event.NotificationEvent;

public interface SysNotificationService {

    /** 当前用户的通知分页。 */
    IPage<Notification.VO> pageMine(PageRequest page, Notification.Query query);

    /** 当前用户未读数量。 */
    long unreadCount();

    /** 标记单条通知已读。 */
    boolean markRead(String id);

    /** 当前用户全部标记已读。 */
    boolean markAllRead();

    /** 批量保存事件对应的通知记录（每个接收人一条），返回落库后的记录列表。 */
    java.util.List<com.byebye0316.core.notification.entity.SysNotification> saveFromEvent(NotificationEvent event);
}
