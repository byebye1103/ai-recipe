package com.byebye0316.core.tool.service;

import com.byebye0316.core.tool.dto.Tool;
import com.byebye0316.core.tool.entity.SysTool;

import java.util.List;

public interface SysToolService {

    /** 工具列表（全量，按关键字/状态过滤），管理页使用。 */
    List<Tool.VO> list(Tool.Query query);

    /** 工具详情。 */
    Tool.VO detail(String id);

    /** 新建工具，返回工具 id。 */
    String create(Tool.CreateRequest request);

    /** 修改工具。 */
    boolean update(String id, Tool.UpdateRequest request);

    /** 删除工具（级联清空租户分配与角色授权）。 */
    boolean remove(String id);

    /** 超管把工具分配给租户（全量替换）。 */
    void assignTenantTools(String tenantId, List<String> toolIds);

    /** 租户已分配的工具ID列表。 */
    List<String> tenantToolIds(String tenantId);

    /** 可授权的工具：平台身份全部启用工具，租户用户为本租户已分配工具。 */
    List<SysTool> assignableTools();

    /** 把工具授权给角色（全量替换）；租户用户授权范围不得超过本租户已分配工具。 */
    void assignRoleTools(String roleId, List<String> toolIds);

    /** 角色已授权的工具ID列表。 */
    List<String> roleToolIds(String roleId);

    /** 用户可用工具：角色授权 ∩ 租户分配，均为启用状态；平台用户与超管为全部启用工具。 */
    List<SysTool> availableOfUser(String userId);
}
