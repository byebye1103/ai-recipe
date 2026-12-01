package com.byebye0316.common.config;

import com.byebye0316.common.context.TenantContextHolder;
import org.springframework.core.task.TaskDecorator;
import org.springframework.util.StringUtils;

/**
 * 提交任务时快照租户上下文，执行时恢复并在结束后清理。
 * 供异步线程池复用（AI 落库、通知推送），保证租户拦截器在异步写库时同样生效。
 */
public class TenantCopyTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        String tenantId = TenantContextHolder.get();
        return () -> {
            if (StringUtils.hasText(tenantId)) {
                TenantContextHolder.set(tenantId);
            }
            try {
                runnable.run();
            } finally {
                TenantContextHolder.clear();
            }
        };
    }
}
