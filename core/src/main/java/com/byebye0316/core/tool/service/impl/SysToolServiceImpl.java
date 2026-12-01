package com.byebye0316.core.tool.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.tenant.constant.TenantConstants;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.core.tool.convert.SysToolConvert;
import com.byebye0316.core.role.service.impl.SysRoleServiceImpl;
import com.byebye0316.core.tool.dto.Tool;
import com.byebye0316.core.role.entity.SysRole;
import com.byebye0316.core.role.entity.SysRoleTool;
import com.byebye0316.core.tenant.entity.SysTenantTool;
import com.byebye0316.core.tool.entity.SysTool;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.role.mapper.SysRoleMapper;
import com.byebye0316.core.role.mapper.SysRoleToolMapper;
import com.byebye0316.core.tenant.mapper.SysTenantToolMapper;
import com.byebye0316.core.tool.mapper.SysToolMapper;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.tool.service.SysToolService;
import com.byebye0316.core.auth.util.CurrentUser;
import com.byebye0316.common.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SysToolServiceImpl
        extends ServiceImpl<SysToolMapper, SysTool>
        implements SysToolService {

    private final SysTenantToolMapper sysTenantToolMapper;
    private final SysRoleToolMapper sysRoleToolMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleService sysRoleService;
    private final SysToolConvert sysToolConvert;

    @Override
    public List<Tool.VO> list(Tool.Query query) {
        List<SysTool> tools = lambdaQuery()
                .and(query != null && StringUtils.hasText(query.keyword()),
                        wrapper -> wrapper.like(SysTool::getName, query.keyword())
                                          .or()
                                          .like(SysTool::getCode, query.keyword()))
                .eq(query != null && query.status() != null, SysTool::getStatus, query.status())
                .orderByAsc(SysTool::getSortNo)
                .orderByAsc(SysTool::getId)
                .list();
        return tools.stream().map(sysToolConvert::toVO).toList();
    }

    @Override
    public Tool.VO detail(String id) {
        SysTool tool = getById(id);
        if (tool == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "工具不存在");
        }
        return sysToolConvert.toVO(tool);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(Tool.CreateRequest request) {
        SysTool exists = lambdaQuery().eq(SysTool::getCode, request.code()).one();
        if (exists != null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "工具编码已存在");
        }
        SysTool tool = sysToolConvert.fromCreate(request);
        save(tool);
        return tool.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(String id, Tool.UpdateRequest request) {
        SysTool tool = getById(id);
        if (tool == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "工具不存在");
        }
        sysToolConvert.update(request, tool);
        updateById(tool);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean remove(String id) {
        SysTool tool = getById(id);
        if (tool == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "工具不存在");
        }
        sysTenantToolMapper.delete(where(SysTenantTool::getToolId, id));
        sysRoleToolMapper.delete(where(SysRoleTool::getToolId, id));
        return removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignTenantTools(String tenantId, List<String> toolIds) {
        if (!StringUtils.hasText(tenantId)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "租户ID不能为空");
        }
        List<String> target = toolIds == null ? List.of() : new LinkedHashSet<>(toolIds).stream().toList();
        for (String toolId : target) {
            if (getById(toolId) == null) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "工具不存在：" + toolId);
            }
        }
        sysTenantToolMapper.delete(where(SysTenantTool::getTenantId, tenantId));
        for (String toolId : target) {
            sysTenantToolMapper.insert(SysTenantTool.builder()
                                             .tenantId(tenantId)
                                             .toolId(toolId)
                                             .build());
        }
    }

    @Override
    public List<String> tenantToolIds(String tenantId) {
        if (!StringUtils.hasText(tenantId)) {
            return List.of();
        }
        return sysTenantToolMapper.selectList(where(SysTenantTool::getTenantId, tenantId))
                .stream().map(SysTenantTool::getToolId).toList();
    }

    @Override
    public List<SysTool> assignableTools() {
        List<SysTool> all = lambdaQuery().eq(SysTool::getStatus, 1)
                                         .orderByAsc(SysTool::getSortNo)
                                         .orderByAsc(SysTool::getId)
                                         .list();
        // 平台身份（含超管）可分配全部启用工具；租户用户仅本租户已分配工具
        if (!TenantContextHolder.isPresent() || SecurityUtil.hasRole(SysRoleServiceImpl.CODE_SUPER_ADMIN)) {
            return all;
        }
        List<String> allowed = tenantToolIds(TenantContextHolder.get());
        return all.stream().filter(tool -> allowed.contains(tool.getId())).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoleTools(String roleId, List<String> toolIds) {
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "角色不存在");
        }
        List<String> target = toolIds == null ? List.of() : new LinkedHashSet<>(toolIds).stream().toList();
        // 租户用户授权范围：不得超过本租户已分配工具；平台身份/超管不受限
        if (TenantContextHolder.isPresent() && !SecurityUtil.hasRole(SysRoleServiceImpl.CODE_SUPER_ADMIN)) {
            List<String> allowed = tenantToolIds(TenantContextHolder.get());
            List<String> excess = target.stream().filter(id -> !allowed.contains(id)).distinct().toList();
            if (!excess.isEmpty()) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "存在超出可授权范围的工具");
            }
        }
        sysRoleToolMapper.delete(where(SysRoleTool::getRoleId, roleId));
        for (String toolId : target) {
            if (getById(toolId) == null) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "工具不存在：" + toolId);
            }
            SysRoleTool grant = SysRoleTool.builder()
                    .tenantId(role.getTenantId())
                    .roleId(roleId)
                    .toolId(toolId)
                    .build();
            sysRoleToolMapper.insert(grant);
        }
    }

    @Override
    public List<String> roleToolIds(String roleId) {
        return sysRoleToolMapper.selectList(where(SysRoleTool::getRoleId, roleId))
                .stream().map(SysRoleTool::getToolId).toList();
    }

    @Override
    public List<SysTool> availableOfUser(String userId) {
        List<SysTool> all = lambdaQuery().eq(SysTool::getStatus, 1)
                                         .orderByAsc(SysTool::getSortNo)
                                         .orderByAsc(SysTool::getId)
                                         .list();
        // 平台用户与超管角色全量可用；其余用户按角色授权过滤
        if (!TenantContextHolder.isPresent() || SecurityUtil.hasRole(SysRoleServiceImpl.CODE_SUPER_ADMIN)) {
            return all;
        }
        List<String> roleIds = sysRoleService.roleIdsOfUser(userId);
        if (roleIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<SysRoleTool> inWrapper = new LambdaQueryWrapper<>();
        inWrapper.in(SysRoleTool::getRoleId, roleIds);
        List<String> granted = sysRoleToolMapper.selectList(inWrapper)
                .stream().map(SysRoleTool::getToolId).distinct().toList();
        if (granted.isEmpty()) {
            return List.of();
        }
        // 双重约束：角色已授权 且 本租户已被超管分配（租户被收回分配时角色授权即时失效）
        List<String> tenantAllowed = tenantToolIds(TenantContextHolder.get());
        return all.stream()
                  .filter(tool -> granted.contains(tool.getId()) && tenantAllowed.contains(tool.getId()))
                  .toList();
    }

    private <T> LambdaQueryWrapper<T> where(SFunction<T, ?> column, Object value) {
        LambdaQueryWrapper<T> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(column, value);
        return wrapper;
    }
}
