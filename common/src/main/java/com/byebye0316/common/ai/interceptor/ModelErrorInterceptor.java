package com.byebye0316.common.ai.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import reactor.core.publisher.Flux;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.Locale;

/**
 * 模型错误兜底：网络/超时类自动重试（指数退避），任何最终失败转成
 * {@link ModelServiceException}（细分 code + 友好文案），原始上游错误只进日志不透传前端。
 *
 * <p>必须放在拦截器链最内层（紧贴 base handler）：重试直接订阅底层冷 Flux 重新发请求，
 * 外层 QuotaInterceptor 的 usage 扣减只会在最终成功/失败时触发一次，不会重复扣。</p>
 */
@Slf4j
public class ModelErrorInterceptor extends ModelInterceptor {

    private static final int MAX_ATTEMPTS = 3;
    private static final Duration INITIAL_BACKOFF = Duration.ofMillis(500);

    @Override
    public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
        try {
            ModelResponse response = handler.call(request);
            Object message = response.getMessage();
            if (message instanceof Flux<?> flux) {
                Flux<?> guarded = retryAndMap(flux);
                return new ModelResponse(guarded, response.getChatResponse());
            }
            return handleSyncResponse(response, handler, request);
        } catch (Exception exception) {
            throw toServiceException(exception);
        }
    }

    private <T> Flux<T> retryAndMap(Flux<T> upstream) {
        return upstream
                .retryWhen(Retry.backoff(MAX_ATTEMPTS - 1L, INITIAL_BACKOFF)
                        .jitter(0.25)
                        .filter(this::isRetryable)
                        .doBeforeRetry(signal -> log.warn("模型调用失败，第 {} 次重试：{}",
                                signal.totalRetries() + 1, signal.failure().getMessage()))
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .onErrorMap(this::toServiceException);
    }

    /**
     * 非流式路径：框架把同步异常吞成 "Exception: xxx" 助手消息，这里识别并重试/转异常。
     */
    private ModelResponse handleSyncResponse(ModelResponse response, ModelCallHandler handler, ModelRequest request) {
        Object message = response.getMessage();
        if (!(message instanceof AssistantMessage assistant)
                || assistant.getText() == null
                || !assistant.getText().startsWith("Exception:")) {
            return response;
        }
        String detail = assistant.getText();
        log.warn("模型返回异常消息：{}", detail);
        if (!isRetryableText(detail)) {
            throw toServiceException(new IllegalStateException(detail));
        }
        for (int attempt = 1; attempt < MAX_ATTEMPTS; attempt++) {
            try {
                Thread.sleep(INITIAL_BACKOFF.toMillis() * (1L << (attempt - 1)));
                ModelResponse retried = handler.call(request);
                Object retriedMessage = retried.getMessage();
                if (!(retriedMessage instanceof AssistantMessage text)
                        || text.getText() == null
                        || !text.getText().startsWith("Exception:")) {
                    return retried;
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw toServiceException(new IllegalStateException(detail));
    }

    private boolean isRetryable(Throwable error) {
        return isRetryableText(error == null ? null : error.getMessage());
    }

    private boolean isRetryableText(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("timeout") || lower.contains("connection") || lower.contains("i/o error")
                || lower.contains("remote host terminated") || lower.contains("handshake")
                || lower.contains("socket") || lower.contains("network") || lower.contains("429");
    }

    private ModelServiceException toServiceException(Throwable error) {
        String raw = error == null ? "" : String.valueOf(error.getMessage());
        String lower = raw.toLowerCase(Locale.ROOT);
        log.error("模型调用失败（原始错误仅记录，不透传前端）：{}", raw, error);

        String code;
        String friendly;
        if (lower.contains("429") || lower.contains("rate limit") || lower.contains("too many requests")) {
            code = ModelServiceException.RATE_LIMITED;
            friendly = "请求过于频繁，请稍后再试";
        } else if (lower.contains("400") || lower.contains("401") || lower.contains("403")
                || lower.contains("invalidparameter") || lower.contains("url error")
                || lower.contains("api key") || lower.contains("unauthorized")) {
            code = ModelServiceException.CONFIG;
            friendly = "模型服务配置异常，请联系管理员";
        } else if (isRetryableText(raw)) {
            code = ModelServiceException.NETWORK;
            friendly = "服务暂时不可用，请稍后重试";
        } else {
            code = ModelServiceException.UNKNOWN;
            friendly = "模型调用失败，请稍后重试";
        }
        return new ModelServiceException(code, friendly, error);
    }

    @Override
    public String getName() {
        return "ModelErrorGuard";
    }
}
