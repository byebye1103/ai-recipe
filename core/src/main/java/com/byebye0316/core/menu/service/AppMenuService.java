package com.byebye0316.core.menu.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.core.menu.entity.AppMenu;

import java.util.List;

public interface AppMenuService extends IService<AppMenu> {

    /**
     * 前端路由用：全部启用菜单，包括隐藏项（visible=0）。
     * 隐藏项不展示在导航中，但会注册为独立路由（新增/编辑/详情页）。
     */
    List<AppMenu> nav();

    /** 管理页用：全部菜单，按排序号 */
    List<AppMenu> all();

    AppMenu create(String name, String path, String icon, String component, String menuType,
                   String perms, String parentId, Integer sortNo, Integer visible, Integer status,
                   String routeMeta);

    AppMenu update(String id, String name, String path, String icon, String component, String menuType,
                   String perms, String parentId, Integer sortNo, Integer visible, Integer status,
                   String routeMeta);

    boolean removeMenu(String id);
}
