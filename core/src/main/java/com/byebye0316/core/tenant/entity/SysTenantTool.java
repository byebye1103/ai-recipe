package com.byebye0316.core.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 租户工具分配（超管把工具分配给租户）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysTenantTool {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    private String tenantId;

    private String toolId;

    private LocalDateTime gmtCreate;
}
