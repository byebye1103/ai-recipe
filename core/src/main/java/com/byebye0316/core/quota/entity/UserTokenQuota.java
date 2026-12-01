package com.byebye0316.core.quota.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户Token额度表
 *
 * @TableName user_token_quota
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserTokenQuota {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /** 所属租户ID，NULL为平台用户 */
    private String tenantId;

    /** 用户ID */
    private String userId;

    /** 总额度（token） */
    private Long totalQuota;

    /** 可用额度（token） */
    private Long availableQuota;

    /** 用户名（非入库字段，用于列表展示） */
    @TableField(exist = false)
    private String username;

    /** 用户昵称（非入库字段） */
    @TableField(exist = false)
    private String nickname;

    /** 租户名称（非入库字段） */
    @TableField(exist = false)
    private String tenantName;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
