package com.byebye0316.core.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 站内通知表
 *
 * @TableName sys_notification
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysNotification {

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 所属租户ID
     */
    private String tenantId;

    /**
     * 接收用户ID
     */
    private String userId;

    /**
     * 通知标题
     */
    private String title;

    /**
     * 通知内容
     */
    private String content;

    /**
     * 通知类型：INFO/SUCCESS/WARNING
     */
    private String notifyType;

    /**
     * 业务类型：USER/SYSTEM
     */
    private String bizType;

    /**
     * 业务记录ID
     */
    private String bizId;

    /**
     * 是否已读：0未读，1已读
     */
    private Integer readFlag;

    /**
     * 已读时间
     */
    private LocalDateTime readTime;

    /**
     * 通知时间
     */
    private LocalDateTime gmtCreate;
}
