package com.byebye0316.business.ai.checkpoint;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.checkpoint.BaseCheckpointSaver.Tag;
import com.alibaba.cloud.ai.graph.checkpoint.Checkpoint;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.serializer.StateSerializer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedList;
import java.util.UUID;

/**
 * 会话检查点持久化到业务表 ai_chat_session.checkpoint_state，替代框架 MysqlSaver
 * （不再自动创建 GRAPH_THREAD / GRAPH_CHECKPOINT）。
 *
 * <p>threadId 形如 {@code userId:sessionCode}；按 (user_id, session_code) 唯一定位会话行。
 * 状态用框架 StateSerializer 序列化为 base64（保留 Spring AI 消息多态类型），
 * 未经租户拦截器（threadId 已绑定 userId，天然隔离）。</p>
 */
@Slf4j
public class BusinessTableCheckpointSaver extends MemorySaver {

    private static final String DEFAULT_THREAD = "$default";
    private static final String META_TENANT_ID = "tenantId";
    private static final StateSerializer SERIALIZER = StateGraph.DEFAULT_JACKSON_SERIALIZER;

    private final JdbcTemplate jdbc;

    public BusinessTableCheckpointSaver(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    @Override
    protected LinkedList<Checkpoint> loadedCheckpoints(RunnableConfig config, LinkedList<Checkpoint> defaultValue) throws Exception {
        if (!defaultValue.isEmpty()) {
            return defaultValue;
        }
        Key key = Key.of(config.threadId().orElse(DEFAULT_THREAD));
        if (key == null) {
            return defaultValue;
        }
        String encoded = jdbc.query(
                "SELECT checkpoint_state FROM ai_chat_session WHERE user_id = ? AND session_code = ? AND is_deleted = 0",
                rs -> rs.next() ? rs.getString(1) : null,
                key.userId(), key.sessionCode()
        );
        if (encoded == null || encoded.isBlank()) {
            return defaultValue;
        }
        try {
            defaultValue.add(decode(encoded));
        } catch (Exception exception) {
            log.warn("Decode checkpoint failed, thread={}", config.threadId().orElse(DEFAULT_THREAD), exception);
        }
        return defaultValue;
    }

    @Override
    protected void insertedCheckpoint(RunnableConfig config, LinkedList<Checkpoint> checkpoints, Checkpoint checkpoint) throws Exception {
        store(config, checkpoint);
    }

    @Override
    protected void updatedCheckpoint(RunnableConfig config, LinkedList<Checkpoint> checkpoints, Checkpoint checkpoint) throws Exception {
        store(config, checkpoint);
    }

    @Override
    protected void releasedCheckpoints(RunnableConfig config, LinkedList<Checkpoint> checkpoints, Tag tag) {
        // 历史快照保留在会话行，不随 release 删除；下次请求按 threadId 恢复
    }

    private void store(RunnableConfig config, Checkpoint checkpoint) {
        Key key = Key.of(config.threadId().orElse(DEFAULT_THREAD));
        if (key == null) {
            return;
        }
        String encoded = encode(checkpoint);
        String tenantId = config.metadata(META_TENANT_ID)
                                .map(String::valueOf)
                                .orElse(null);
        jdbc.update(
                "INSERT INTO ai_chat_session (id, tenant_id, user_id, session_code, checkpoint_state) " +
                "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE checkpoint_state = VALUES(checkpoint_state)",
                UUID.randomUUID().toString(), tenantId, key.userId(), key.sessionCode(), encoded
        );
    }

    static String encode(Checkpoint checkpoint) {
        try {
            byte[] state = SERIALIZER.dataToBytes(checkpoint.getState());
            String base64 = Base64.getEncoder().encodeToString(state);
            return String.join("\n",
                    nvl(checkpoint.getId()),
                    nvl(checkpoint.getNodeId()),
                    nvl(checkpoint.getNextNodeId()),
                    base64
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Encode checkpoint failed", exception);
        }
    }

    static Checkpoint decode(String encoded) throws Exception {
        String[] parts = encoded.split("\\n", 4);
        if (parts.length < 4) {
            throw new IllegalArgumentException("Malformed checkpoint payload");
        }
        byte[] state = Base64.getDecoder().decode(parts[3].getBytes(StandardCharsets.US_ASCII));
        return Checkpoint.builder()
                         .id(parts[0])
                         .nodeId(parts[1].isEmpty() ? null : parts[1])
                         .nextNodeId(parts[2].isEmpty() ? null : parts[2])
                         .state(SERIALIZER.dataFromBytes(state))
                         .build();
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    /** threadId = userId + ":" + sessionCode */
    record Key(String userId, String sessionCode) {
        static Key of(String threadId) {
            int index = threadId == null ? -1 : threadId.indexOf(':');
            if (index <= 0 || index == threadId.length() - 1) {
                return null;
            }
            return new Key(threadId.substring(0, index), threadId.substring(index + 1));
        }
    }
}
