package com.byebye0316.business.ai.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import com.byebye0316.core.quota.service.TokenQuotaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuotaInterceptorTest {

    private TokenQuotaService tokenQuotaService;
    private QuotaInterceptor interceptor;

    @BeforeEach
    void setUp() {
        tokenQuotaService = mock(TokenQuotaService.class);
        interceptor = new QuotaInterceptor(tokenQuotaService);
    }

    @Test
    void exhaustedQuotaSkipsModelCall() {
        when(tokenQuotaService.availableOf("u1")).thenReturn(0L);
        AtomicBoolean called = new AtomicBoolean(false);
        ModelCallHandlerStub handler = new ModelCallHandlerStub(called);

        ModelResponse response = interceptor.interceptModel(request("u1"), handler);

        assertFalse(called.get());
        assertInstanceOf(AssistantMessage.class, response.getMessage());
        assertEquals(QuotaInterceptor.QUOTA_EXCEEDED_MESSAGE,
                ((AssistantMessage) response.getMessage()).getText());
    }

    @Test
    void successfulCallDeductsActualUsage() {
        when(tokenQuotaService.availableOf("u1")).thenReturn(100L);
        ChatResponse chatResponse = mock(ChatResponse.class);
        ChatResponseMetadata metadata = mock(ChatResponseMetadata.class);
        when(chatResponse.getMetadata()).thenReturn(metadata);
        when(metadata.getUsage()).thenReturn(new DefaultUsage(3, 4));
        AtomicBoolean called = new AtomicBoolean(false);

        interceptor.interceptModel(request("u1"), new ModelCallHandlerStub(called, chatResponse));

        assertTrue(called.get());
        verify(tokenQuotaService).consume("u1", 7L);
    }

    @Test
    void anonymousUserIsNotCheckedOrDeducted() {
        AtomicBoolean called = new AtomicBoolean(false);

        interceptor.interceptModel(request(QuotaInterceptor.ANONYMOUS_USER_ID),
                new ModelCallHandlerStub(called));

        assertTrue(called.get());
        verifyNoInteractions(tokenQuotaService);
    }

    private static ModelRequest request(String userId) {
        Map<String, Object> context = new HashMap<>();
        context.put(QuotaInterceptor.USER_ID_KEY, userId);
        return ModelRequest.builder().context(context).build();
    }

    private static class ModelCallHandlerStub
            implements com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler {
        private final AtomicBoolean called;
        private final ChatResponse response;

        private ModelCallHandlerStub(AtomicBoolean called) {
            this(called, null);
        }

        private ModelCallHandlerStub(AtomicBoolean called, ChatResponse response) {
            this.called = called;
            this.response = response;
        }

        @Override
        public ModelResponse call(ModelRequest request) {
            called.set(true);
            return response == null
                    ? ModelResponse.of(new AssistantMessage("ok"))
                    : ModelResponse.of(new AssistantMessage("ok"), response);
        }
    }
}
