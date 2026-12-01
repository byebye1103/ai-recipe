package com.byebye0316.core.menu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 系统菜单配置
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppMenu {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    private String parentId;

    private String name;

    private String path;

    private String icon;

    /** 页面组件路径，相对 src */
    private String component;

    /** 菜单类型：M目录 C页面 F按钮 */
    private String menuType;

    /** 权限标识，如 system:user:remove；按钮型菜单承载，接口按此校验 */
    private String perms;

    /** 路由元信息 JSON，如 {"readonly":true}；隐藏表单路由使用 */
    private String routeMeta;

    private Integer sortNo;

    private Integer visible;

    private Integer status;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
