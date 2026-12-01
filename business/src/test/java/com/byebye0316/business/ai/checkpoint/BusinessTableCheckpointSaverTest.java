package com.byebye0316.business.ai.checkpoint;

import com.alibaba.cloud.ai.graph.checkpoint.Checkpoint;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class BusinessTableCheckpointSaverTest {

    @Test
    void shouldRoundTripCheckpointWithPolymorphicMessages() throws Exception {
        List<Message> messages = List.of(
                new UserMessage("北京天气"),
                AssistantMessage.builder().content("今天晴").build()
        );
        Checkpoint origin = Checkpoint.builder()
                                      .id("cp-1")
                                      .nodeId("agent-model")
                                      .nextNodeId("agent-tool")
                                      .state(Map.of("messages", messages))
                                      .build();

        String encoded = BusinessTableCheckpointSaver.encode(origin);
        Checkpoint restored = BusinessTableCheckpointSaver.decode(encoded);

        assertEquals("cp-1", restored.getId());
        assertEquals("agent-model", restored.getNodeId());
        assertEquals("agent-tool", restored.getNextNodeId());
        @SuppressWarnings("unchecked")
        List<Message> restoredMessages = (List<Message>) restored.getState().get("messages");
        assertEquals(2, restoredMessages.size());
        assertInstanceOf(UserMessage.class, restoredMessages.get(0));
        assertEquals("北京天气", restoredMessages.get(0).getText());
        assertInstanceOf(AssistantMessage.class, restoredMessages.get(1));
        assertEquals("今天晴", restoredMessages.get(1).getText());
    }

    @Test
    void shouldParseThreadKey() {
        assertEquals("u-1", BusinessTableCheckpointSaver.Key.of("u-1:sess-1").userId());
        assertEquals("sess-1", BusinessTableCheckpointSaver.Key.of("u-1:sess-1").sessionCode());
        assertEquals(null, BusinessTableCheckpointSaver.Key.of("no-colon"));
    }
}
