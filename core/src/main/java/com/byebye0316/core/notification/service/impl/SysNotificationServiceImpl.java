package com.byebye0316.core.notification.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.notification.dto.Notification;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.notification.entity.SysNotification;
import com.byebye0316.core.notification.event.NotificationEvent;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.notification.mapper.SysNotificationMapper;
import com.byebye0316.core.notification.service.SysNotificationService;
import com.byebye0316.core.auth.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SysNotificationServiceImpl
        extends ServiceImpl<SysNotificationMapper, SysNotification>
        implements SysNotificationService {

    @Override
    public IPage<Notification.VO> pageMine(PageRequest page, Notification.Query query) {
        return lambdaQuery()
                .eq(SysNotification::getUserId, CurrentUser.getUserId())
                .eq(query.readFlag() != null, SysNotification::getReadFlag, query.readFlag())
                .orderByDesc(SysNotification::getGmtCreate)
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(this::toVO);
    }

    @Override
    public long unreadCount() {
        return lambdaQuery()
                .eq(SysNotification::getUserId, CurrentUser.getUserId())
                .eq(SysNotification::getReadFlag, 0)
                .count();
    }

    @Override
    public boolean markRead(String id) {
        SysNotification notification = getById(id);
        if (notification == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "通知不存在");
        }
        // 只允许标记自己的通知
        if (!CurrentUser.getUserId().equals(notification.getUserId())) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "无权操作他人通知");
        }
        if (Integer.valueOf(1).equals(notification.getReadFlag())) {
            return true;
        }
        notification.setReadFlag(1);
        notification.setReadTime(LocalDateTime.now());
        return updateById(notification);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAllRead() {
        lambdaUpdate()
                .eq(SysNotification::getUserId, CurrentUser.getUserId())
                .eq(SysNotification::getReadFlag, 0)
                .set(SysNotification::getReadFlag, 1)
                .set(SysNotification::getReadTime, LocalDateTime.now())
                .update();
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<SysNotification> saveFromEvent(NotificationEvent event) {
        LocalDateTime now = LocalDateTime.now();
        List<SysNotification> records = event.userIds().stream()
                .distinct()
                .map(userId -> SysNotification.builder()
                        .tenantId(event.tenantId())
                        .userId(userId)
                        .title(event.title())
                        .content(event.content())
                        .notifyType(event.notifyType() == null ? "INFO" : event.notifyType())
                        .bizType(event.bizType())
                        .bizId(event.bizId())
                        .readFlag(0)
                        .gmtCreate(now)
                        .build())
                .toList();
        saveBatch(records);
        return records;
    }

    private Notification.VO toVO(SysNotification entity) {
        return new Notification.VO(
                entity.getId(),
                entity.getTitle(),
                entity.getContent(),
                entity.getNotifyType(),
                entity.getBizType(),
                entity.getBizId(),
                entity.getReadFlag(),
                entity.getReadTime(),
                entity.getGmtCreate()
        );
    }
}
