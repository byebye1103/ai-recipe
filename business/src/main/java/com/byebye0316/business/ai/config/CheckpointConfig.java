package com.byebye0316.business.ai.config;

import com.byebye0316.business.ai.checkpoint.BusinessTableCheckpointSaver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * 会话检查点持久化：按 threadId 保存图状态（含消息历史）到 ai_chat_session.checkpoint_state，
 * 跨重启恢复；不额外创建框架 GRAPH_* 表。
 */
@Configuration
public class CheckpointConfig {

    @Bean
    public BusinessTableCheckpointSaver checkpointSaver(DataSource dataSource) {
        return new BusinessTableCheckpointSaver(dataSource);
    }
}
