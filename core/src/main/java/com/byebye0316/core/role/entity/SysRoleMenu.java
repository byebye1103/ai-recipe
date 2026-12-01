package com.byebye0316.core.role.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色菜单授权表
 *
 * @TableName sys_role_menu
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysRoleMenu {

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
     * 角色ID
     */
    private String roleId;

    /**
     * 菜单ID
     */
    private String menuId;

    /**
     * 授权时间
     */
    private LocalDateTime gmtCreate;
}
