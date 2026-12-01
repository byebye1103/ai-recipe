package com.byebye0316.common.config;

import com.byebye0316.common.context.TenantContextHolder;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;

import java.util.Set;

/**
 * 租户行级过滤策略：
 * - 固定忽略表：租户主档自身、平台级配置表（菜单/字典）；
 * - 当前线程无租户上下文（平台超管 / 匿名 / 平台任务）时忽略全部过滤，全量可见；
 * - 有租户上下文时按 tenant_id 列过滤。
 */
public class ProjectTenantLineHandler
        implements com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler {

    /** 平台级表：不做租户过滤，新数据也不写入租户列。 */
    private static final Set<String> IGNORE_TABLES = Set.of(
            "sys_tenant",
            "app_menu",
            "sys_dict_type",
            "sys_dict",
            "flyway_schema_history"
    );

    @Override
    public Expression getTenantId() {
        return new StringValue(TenantContextHolder.get());
    }

    @Override
    public boolean ignoreTable(String tableName) {
        String name = tableName.toLowerCase().replace("`", "");
        if (IGNORE_TABLES.contains(name)) {
            return true;
        }
        // 无租户上下文：平台级访问，跳过过滤
        return !TenantContextHolder.isPresent();
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }
}
