package com.byebye0316.core.role.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色信息表
 *
 * @TableName sys_role
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysRole {

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 所属租户ID，NULL为平台级角色
     */
    private String tenantId;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 角色编码，如 SUPER_ADMIN
     */
    private String roleCode;

    /**
     * 排序号，越小越靠前
     */
    private Integer sortNo;

    /**
     * 状态：0停用，1启用
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 是否删除：0否，1是
     */
    @TableLogic
    private Integer isDeleted;

    /**
     * 创建时间
     */
    private LocalDateTime gmtCreate;

    /**
     * 修改时间
     */
    private LocalDateTime gmtModified;
}
