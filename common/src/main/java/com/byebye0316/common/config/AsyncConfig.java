package com.byebye0316.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 应用异步配置。
 *
 * <p>AI 对话数据落库使用单线程线程池，保证同一会话的消息序号串行分配；
 * 通知推送使用独立双线程池。两者都经 TaskDecorator 传递租户上下文，
 * 使租户拦截器在异步写库时同样生效。</p>
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean("aiPersistenceExecutor")
    public Executor aiPersistenceExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(512);
        executor.setThreadNamePrefix("ai-persist-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        executor.setTaskDecorator(new TenantCopyTaskDecorator());
        executor.initialize();
        return executor;
    }

    @Bean("notificationExecutor")
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(1024);
        executor.setThreadNamePrefix("notification-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(5);
        executor.setTaskDecorator(new TenantCopyTaskDecorator());
        executor.initialize();
        return executor;
    }
}
