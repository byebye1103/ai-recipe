package com.byebye0316.business.ai;

import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.OpenTelemetryTracingAutoConfiguration;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.otlp.OtlpTracingAutoConfiguration;
import com.alibaba.cloud.ai.autoconfigure.arms.ArmsAutoConfiguration;
import com.alibaba.cloud.ai.observation.model.ChatModelInputObservationHandler;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration;
import org.springframework.boot.micrometer.tracing.autoconfigure.MicrometerTracingAutoConfiguration;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证可观测配置能驱动 OTLP Tracer Bean 创建，不依赖数据库。
 */
class ObservabilityAutoConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    OpenTelemetrySdkAutoConfiguration.class,
                    OpenTelemetryTracingAutoConfiguration.class,
                    OtlpTracingAutoConfiguration.class
                                                        ));

    @Test
    void shouldCreateOtlpTracerFromConfig() {
        runner.withPropertyValues(
                "management.tracing.sampling.probability=1.0",
                "management.otlp.tracing.export.enabled=true",
                "management.otlp.tracing.endpoint=http://localhost:4318/v1/traces",
                "management.opentelemetry.resource-attributes.service.name=saas-agent"
                                 )
              .run(context -> {
                  assertNotNull(context.getBean(Tracer.class), "应创建 OTel Tracer Bean");
                  assertTrue(context.getBeansOfType(
                          io.opentelemetry.sdk.trace.SdkTracerProvider.class
                                                    ).size() > 0);
              });
    }

    /**
     * 端到端导出验证：本机起 HTTP 端点充当 OTLP 接收器，
     * 发起一个 observation，等待 BatchSpanProcessor flush 后断言收到导出请求。
     * 若失败说明 Boot4 观测→OTLP 导出链断裂（配置/自动配置问题），与业务代码无关。
     */
    @Test
    void shouldExportOtlpSpanToEndpoint() throws Exception {
        AtomicInteger received = new AtomicInteger();
        List<byte[]> bodies = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/traces", exchange -> {
            byte[] body = exchange.getRequestBody().readAllBytes();
            bodies.add(body);
            received.incrementAndGet();
            exchange.sendResponseHeaders(200, 0);
            exchange.close();
        });
        server.start();
        int port = server.getAddress().getPort();
        try {
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(
                            ObservationAutoConfiguration.class,
                            MicrometerTracingAutoConfiguration.class,
                            OpenTelemetrySdkAutoConfiguration.class,
                            OpenTelemetryTracingAutoConfiguration.class,
                            OtlpTracingAutoConfiguration.class
                                                            ))
                    .withPropertyValues(
                            "management.tracing.sampling.probability=1.0",
                            // Boot 4.2 键名：management.opentelemetry.tracing.export.otlp.*
                            "management.opentelemetry.tracing.export.otlp.endpoint=http://127.0.0.1:" + port + "/v1/traces",
                            "management.opentelemetry.tracing.export.otlp.transport=http"
                                         )
                    .run(context -> {
                        assertTrue(context.getStartupFailure() == null, "上下文应启动成功: " + context.getStartupFailure());
                        io.micrometer.observation.ObservationRegistry registry =
                                context.getBean(io.micrometer.observation.ObservationRegistry.class);
                        io.micrometer.observation.Observation.createNotStarted("probe-observation", registry)
                                                          .lowCardinalityKeyValue("k", "v")
                                                          .observe(() -> { });
                    });
            // BatchSpanProcessor 默认 5s flush，等待最多 12s
            for (int i = 0; i < 24 && received.get() == 0; i++) {
                Thread.sleep(500);
            }
            assertTrue(received.get() > 0, "OTLP 端点应收到 span 导出请求（observation→span→OTLP 链路）");
            assertTrue(!bodies.isEmpty());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void shouldEnableArmsObservationWithCorrectPrefix() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ToolCallingAutoConfiguration.class,
                        ArmsAutoConfiguration.class
                                                        ))
                .withPropertyValues(
                        "spring.ai.alibaba.arms.enabled=true",
                        "spring.ai.alibaba.arms.model.capture-input=true",
                        "spring.ai.alibaba.arms.model.capture-output=true",
                        "spring.ai.alibaba.arms.tool.enabled=true"
                                     )
                .run(context -> {
                    assertTrue(context.getStartupFailure() == null,
                            "ARMS 加载时不应因缺 ToolCallbackResolver/ToolExecutionExceptionProcessor 而启动失败："
                                    + context.getStartupFailure());
                    assertNotNull(context.getBean(org.springframework.ai.model.tool.ToolCallingManager.class),
                            "ARMS 工具调用管理器（toolCallingManager）应成功创建");
                    assertTrue(context.getBeansOfType(ChatModelInputObservationHandler.class).size() > 0,
                            "spring.ai.alibaba.arms.enabled=true 时应创建 ARMS 观测 Handler");
                });

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ToolCallingAutoConfiguration.class,
                        ArmsAutoConfiguration.class
                                                        ))
                .withPropertyValues("ai.alibaba.arms.enabled=true")
                .run(context -> {
                    assertTrue(context.getBeansOfType(ChatModelInputObservationHandler.class).isEmpty(),
                            "顶层 ai.alibaba.arms 前缀不生效，不应创建 ARMS 观测 Handler");
                });
    }
}
