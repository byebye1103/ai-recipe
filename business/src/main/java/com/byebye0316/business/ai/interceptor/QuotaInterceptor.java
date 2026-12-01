package com.byebye0316.business.ai.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import com.byebye0316.core.quota.service.TokenQuotaService;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 额度守护：每次模型调用前校验余额，不足时以助手消息优雅终止 ReAct 循环；
 * 调用成功后从 ChatResponse 取 usage 即时扣减，避免中途失败时漏扣。
 * userId 来自 RunnableConfig.metadata（AgentLlmNode 会把它放进 ModelRequest.context）。
 */
public class QuotaInterceptor extends ModelInterceptor {

    public static final String USER_ID_KEY = "userId";
    public static final String ANONYMOUS_USER_ID = "0";
    public static final String QUOTA_EXCEEDED_MESSAGE = "AI 额度已用尽，请联系管理员调整额度";

    private final TokenQuotaService tokenQuotaService;

    public QuotaInterceptor(TokenQuotaService tokenQuotaService) {
        this.tokenQuotaService = tokenQuotaService;
    }

    @Override
    public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
        String userId = resolveUserId(request);
        if (userId == null) {
            return handler.call(request);
        }
        if (tokenQuotaService.availableOf(userId) <= 0) {
            return ModelResponse.of(new AssistantMessage(QUOTA_EXCEEDED_MESSAGE));
        }

        ModelResponse response = handler.call(request);
        Object message = response.getMessage();
        if (message instanceof Flux<?> flux) {
            AtomicReference<Usage> latest = new AtomicReference<>();
            Flux<?> tracked = flux.doOnNext(chunk -> {
                Usage usage = usageOf(chunk);
                if (usage != null && usage.getTotalTokens() != null) {
                    latest.set(usage);
                }
            }).doOnComplete(() -> consume(latest.get(), userId))
              .doOnError(error -> consume(latest.get(), userId));
            return new ModelResponse(tracked, response.getChatResponse());
        }
        ChatResponse chatResponse = response.getChatResponse();
        consume(chatResponse != null && chatResponse.getMetadata() != null
                ? chatResponse.getMetadata().getUsage()
                : usageOf(message), userId);
        return response;
    }

    private String resolveUserId(ModelRequest request) {
        Map<String, Object> context = request.getContext();
        if (context == null) {
            return null;
        }
        Object value = context.get(USER_ID_KEY);
        if (!(value instanceof String userId) || userId.isBlank() || ANONYMOUS_USER_ID.equals(userId)) {
            return null;
        }
        return userId;
    }

    private Usage usageOf(Object chunk) {
        if (chunk instanceof ChatResponse response && response.getMetadata() != null) {
            return response.getMetadata().getUsage();
        }
        return null;
    }

    private void consume(Usage usage, String userId) {
        if (usage != null && usage.getTotalTokens() != null && usage.getTotalTokens() > 0) {
            tokenQuotaService.consume(userId, usage.getTotalTokens());
        }
    }

    @Override
    public String getName() {
        return "Quota";
    }
}
