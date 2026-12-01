package com.byebye0316.core.role.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色工具授权（租户管理员把权限内工具分配给角色）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysRoleTool {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    private String tenantId;

    private String roleId;

    private String toolId;

    private LocalDateTime gmtCreate;
}
