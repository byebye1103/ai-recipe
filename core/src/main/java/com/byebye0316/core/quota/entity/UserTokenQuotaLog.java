package com.byebye0316.core.quota.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户Token额度调整流水表
 *
 * @TableName user_token_quota_log
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserTokenQuotaLog {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /** 所属租户ID */
    private String tenantId;

    /** 额度记录ID */
    private String quotaId;

    /** 被调整用户ID */
    private String userId;

    /** 变动类型：1增加，2扣减，3初始化 */
    private Integer changeType;

    /** 变动额度（正数） */
    private Long changeAmount;

    /** 变动前总额度 */
    private Long beforeTotal;

    /** 变动后总额度 */
    private Long afterTotal;

    /** 变动前可用额度 */
    private Long beforeAvailable;

    /** 变动后可用额度 */
    private Long afterAvailable;

    /** 操作人ID */
    private String operatorId;

    /** 操作人名称 */
    private String operatorName;

    /** 备注 */
    private String remark;

    private LocalDateTime gmtCreate;
}
