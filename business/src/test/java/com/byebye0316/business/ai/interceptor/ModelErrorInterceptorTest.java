package com.byebye0316.business.ai.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler;
import com.byebye0316.common.ai.interceptor.ModelErrorInterceptor;
import com.byebye0316.common.ai.interceptor.ModelServiceException;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ModelErrorInterceptorTest {

    private ModelErrorInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new ModelErrorInterceptor();
    }

    @Test
    void networkErrorIsClassifiedAndNotExposed() {
        ModelCallHandler handler = request -> ModelResponse.of(
                Flux.error(new RuntimeException("Connection timeout to dashscope")));

        ModelServiceException exception = assertThrows(ModelServiceException.class,
                () -> subscribe(handler));

        assertEquals(ModelServiceException.NETWORK, exception.code());
        assertEquals("服务暂时不可用，请稍后重试", exception.getMessage());
    }

    @Test
    void configErrorIsNotRetriedAndUsesFriendlyMessage() {
        AtomicInteger calls = new AtomicInteger();
        ModelCallHandler handler = request -> {
            calls.incrementAndGet();
            return ModelResponse.of(Flux.error(new RuntimeException("HTTP 400 InvalidParameter: url error")));
        };

        ModelServiceException exception = assertThrows(ModelServiceException.class,
                () -> subscribe(handler));

        assertEquals(ModelServiceException.CONFIG, exception.code());
        assertEquals("模型服务配置异常，请联系管理员", exception.getMessage());
        assertEquals(1, calls.get(), "配置错误不应重试");
    }

    @Test
    void rateLimitErrorUsesRateLimitedCode() {
        ModelCallHandler handler = request -> ModelResponse.of(
                Flux.error(new RuntimeException("429 Too Many Requests")));

        ModelServiceException exception = assertThrows(ModelServiceException.class,
                () -> subscribe(handler));

        assertEquals(ModelServiceException.RATE_LIMITED, exception.code());
        assertEquals("请求过于频繁，请稍后再试", exception.getMessage());
    }

    @Test
    void streamingResponsePassesThroughOnSuccess() {
        org.springframework.ai.chat.model.ChatResponse response =
                org.mockito.Mockito.mock(org.springframework.ai.chat.model.ChatResponse.class);
        ModelCallHandler handler = request -> ModelResponse.of(Flux.just(response));

        assertDoesNotThrow(() -> subscribe(handler));
    }

    @SuppressWarnings("unchecked")
    private void subscribe(ModelCallHandler handler) {
        ModelResponse response = interceptor.interceptModel(ModelRequest.builder().build(), handler);
        ((Flux<Object>) response.getMessage()).blockLast();
    }
}
