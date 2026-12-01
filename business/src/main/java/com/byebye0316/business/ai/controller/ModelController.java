package com.byebye0316.business.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.hook.Hook;
import com.alibaba.cloud.ai.graph.agent.hook.hip.HumanInTheLoopHook;
import com.alibaba.cloud.ai.graph.agent.hook.modelcalllimit.ModelCallLimitHook;
import com.alibaba.cloud.ai.graph.agent.hook.summarization.SummarizationHook;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolInterceptor;
import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.business.ai.dto.AiConfigDto;
import com.byebye0316.business.ai.dto.AiQueryRequest;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.ai.persist.event.AiConversationPersistEvent;
import com.byebye0316.common.result.Result;
import com.byebye0316.business.ai.persist.service.AiConfigService;
import com.byebye0316.core.quota.service.TokenQuotaService;
import com.byebye0316.common.utils.JwtUtil;
import com.byebye0316.common.utils.SecurityUtil;
import com.byebye0316.business.ai.checkpoint.BusinessTableCheckpointSaver;
import com.byebye0316.business.ai.config.AgentGuardConfig.ToolConfirmHookFactory;
import com.byebye0316.common.ai.config.AiChatOptionsFactory;
import com.byebye0316.common.ai.interceptor.ModelServiceException;
import com.byebye0316.business.ai.interceptor.QuotaInterceptor;
import com.byebye0316.core.tool.runtime.AiToolMountService;
import com.byebye0316.business.ai.util.AgUiEventUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@RestController
@Tag(
        name = "AI 配置",
        description = "模型配置、对话"
)
@RequestMapping("/ai")
@RequiredArgsConstructor
public class ModelController {
    private static final String MODEL_NAME = "spring-ai-default";
    private static final String PROVIDER_CODE = "spring-ai";
    private static final String ANONYMOUS_USER_ID = "0";
    private static final String SYSTEM_PROMPT = """
            你是智能助手。用中文回答，给出清晰、可操作的建议。
            信息不足时先说明假设。
            """;

    private final AiConfigService aiConfigService;
    private final ChatModel chatModel;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final JwtUtil jwtUtil;
    private final AgUiEventUtil agUiEventUtil;
    private final TokenQuotaService tokenQuotaService;
    private final AiToolMountService aiToolMountService;
    private final AiChatOptionsFactory aiChatOptionsFactory;
    private final BusinessTableCheckpointSaver checkpointSaver;
    private final ModelCallLimitHook modelCallLimitHook;
    private final ToolConfirmHookFactory toolConfirmHookFactory;
    private final ObjectProvider<SummarizationHook> summarizationHookProvider;
    private final ModelInterceptor modelErrorInterceptor;
    private final ToolInterceptor toolRetryInterceptor;
    private final QuotaInterceptor quotaInterceptor;

    @Operation(
            summary = "分页查询配置",
            description = "按条件分页查询当前用户的模型配置"
    )
    @GetMapping("/config")
    public Result<IPage<AiConfigDto.VO>> page(
            @ParameterObject
            @Valid
            @ModelAttribute
            PageRequest page,
            @ParameterObject
            @Valid
            @ModelAttribute
            AiConfigDto.Query query) {
        return Result.ok(aiConfigService.page(
                page,
                query
                                             ));
    }

    @Operation(
            summary = "配置详情",
            description = "根据配置ID查询详情"
    )
    @GetMapping("/config/{id}")
    public Result<AiConfigDto.VO> detail(
            @Parameter(description = "配置ID")
            @PathVariable
            String id) {
        return Result.ok(aiConfigService.detail(id));
    }

    @Operation(
            summary = "新增配置",
            description = "新增模型配置"
    )
    @PostMapping("/config")
    public Result<String> create(
            @Valid
            @RequestBody
            AiConfigDto.CreateRequest request) {
        SecurityUtil.requirePerms("system:aiConfig:create");
        return Result.ok(aiConfigService.create(request));
    }

    @Operation(
            summary = "修改配置",
            description = "根据配置ID修改模型配置"
    )
    @PutMapping("/config/{id}")
    public Result<Boolean> update(
            @Parameter(description = "配置ID")
            @PathVariable
            String id,
            @Valid
            @RequestBody
            AiConfigDto.UpdateRequest request) {
        SecurityUtil.requirePerms("system:aiConfig:edit");
        return Result.ok(aiConfigService.update(
                id,
                request
                                               ));
    }

    @Operation(
            summary = "删除配置",
            description = "根据配置ID删除模型配置"
    )
    @DeleteMapping("/config/{id}")
    public Result<Boolean> delete(
            @Parameter(description = "配置ID")
            @PathVariable
            String id) {
        SecurityUtil.requirePerms("system:aiConfig:remove");
        return Result.ok(aiConfigService.delete(id));
    }

    @Operation(
            summary = "配置分页（兼容）",
            description = "兼容旧入口的当前用户配置分页"
    )
    @GetMapping("/lists")
    public Result<IPage<AiConfigDto.VO>> getModelList(
            @ParameterObject
            @Valid
            @ModelAttribute
            PageRequest page) {
        return Result.ok(aiConfigService.getModelList(page));
    }

    @Operation(
            summary = "AI 对话",
            description = "POST RunAgentInput，返回 AG-UI SSE 事件流"
    )
    @PostMapping(
            value = "/query",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> queryAgent(
            @RequestBody
            AiQueryRequest input,
            HttpServletRequest request) {
        long start = System.currentTimeMillis();
        AtomicBoolean published = new AtomicBoolean(false);

        String userId = resolveUserId(request);
        String threadId = blankToDefault(
                input.threadId(),
                random32()
                                        );
        String runId = blankToDefault(
                input.runId(),
                random32()
                                     );

        // 未分配额度或额度耗尽：返回一条助手提示消息（不落库、不扣减）
        if (!ANONYMOUS_USER_ID.equals(userId)) {
            long available = tokenQuotaService.availableOf(userId);
            if (available <= 0) {
                return agUiEventUtil.toTextEvent(
                        QuotaInterceptor.QUOTA_EXCEEDED_MESSAGE,
                        threadId,
                        runId
                                                );
            }
        }

        String sessionCode = compactId(threadId);
        String requestId = compactId(runId);
        // 历史消息由 checkpointSaver 按 threadId 维护，本轮只取最新用户输入
        String prompt = lastUserText(input.messages());
        String userText = lastUserText(input.messages());
        String title = firstLine(
                userText,
                128
                                );
        StringBuilder completion = new StringBuilder();
        AtomicReference<long[]> usage = new AtomicReference<>(new long[]{0L, 0L, 0L});
        boolean thinkingEnabled = thinkingRequested(input);

        Flux<NodeOutput> upstream;
        try {
            // 按用户权限装配工具：角色授权 ∩ 租户分配，匿名用户不挂载
            AiToolMountService.MountedTools mounted = ANONYMOUS_USER_ID.equals(userId)
                    ? new AiToolMountService.MountedTools(List.of(), List.of())
                    : aiToolMountService.mountOfUser(userId);
            List<ToolCallback> toolCallbacks = mounted.callbacks();
            // 二次确认 hook 按本次挂载的工具动态构建：require_confirm=1 或全局兜底命中的工具
            HumanInTheLoopHook confirmHook = toolConfirmHookFactory.create(mounted.confirmToolNames());
            // 上下文压缩 hook 按 ai.summarization 配置可选注入（trigger-tokens=0 时不注册）
            List<Hook> hooks = new ArrayList<>(List.of(modelCallLimitHook, confirmHook));
            SummarizationHook summarizationHook = summarizationHookProvider.getIfAvailable();
            if (summarizationHook != null) {
                hooks.add(summarizationHook);
            }
            // 会话执行体：Spring AI Alibaba ReactAgent（ReAct 循环、工具由图内 tool 节点执行）
            var agentBuilder = ReactAgent.builder()
                                         .name("assistant")
                                         .systemPrompt(SYSTEM_PROMPT)
                                         .model(chatModel)
                                         .chatOptions(aiChatOptionsFactory.build(thinkingEnabled, List.of()))
                                         .saver(checkpointSaver)
                                         .hooks(hooks)
                                         .interceptors(quotaInterceptor, toolRetryInterceptor, modelErrorInterceptor);
            if (!toolCallbacks.isEmpty()) {
                agentBuilder.tools(toolCallbacks);
            }
            var agent = agentBuilder.build();
            // thread 上绑定用户标识，防止不同用户猜中同一 threadId 串上下文；
            // tenantId 经 metadata 透传给 saver，保证 checkpoint 会话行带正确租户
            var configBuilder = RunnableConfig.builder()
                                              .threadId(userId + ":" + sessionCode)
                                              .addMetadata(QuotaInterceptor.USER_ID_KEY, userId);
            String tenantId = TenantContextHolder.get();
            if (tenantId != null && !tenantId.isBlank()) {
                configBuilder.addMetadata("tenantId", tenantId);
            }
            // 二次确认恢复：把 AG-UI resume 转成框架 HUMAN_FEEDBACK，从 checkpoint 续跑
            boolean resuming = input.resume() != null && !input.resume().isEmpty();
            if (resuming) {
                configBuilder.addHumanFeedback(agUiEventUtil.toHumanFeedback(input.resume()));
            }
            var config = configBuilder.build();
            // 恢复时不再追加新用户消息，历史由 checkpoint 恢复；新请求才注入本轮输入
            Map<String, Object> streamInput = resuming
                    ? Map.of("messages", List.of())
                    : Map.of("messages", List.of(new UserMessage(prompt)));
            upstream = agent.stream(streamInput, config)
                            .doOnNext(output -> {
                                completion.append(agUiEventUtil.agentChunkText(output));
                                long[] chunkUsage = agUiEventUtil.agentChunkUsage(output);
                                if (chunkUsage != null) {
                                    usage.set(chunkUsage);
                                }
                            });
        } catch (Exception exception) {
            log.error(
                    "AG-UI run failed before streaming",
                    exception
                     );
            publishPersistenceEvent(
                    published,
                    userId,
                    sessionCode,
                    title,
                    requestId,
                    userText,
                    "",
                    start,
                    false,
                    exception,
                    new long[]{0L, 0L, 0L}
                                   );
            upstream = Flux.error(exception);
        }

        Flux<NodeOutput> observed = upstream.doOnComplete(() -> publishPersistenceEvent(
                published,
                userId,
                sessionCode,
                title,
                requestId,
                userText,
                completion.toString(),
                start,
                true,
                null,
                usage.get()
                                     ))
                                            .doOnError(throwable -> publishPersistenceEvent(
                                                    published,
                                                    userId,
                                                    sessionCode,
                                                    title,
                                                    requestId,
                                                    userText,
                                                    completion.toString(),
                                                    start,
                                                    false,
                                                    throwable,
                                                    usage.get()
                                                                                           ));

        return agUiEventUtil.toAgentEvents(
                observed,
                threadId,
                runId,
                thinkingEnabled
                                     );
    }

    private void publishPersistenceEvent(
            AtomicBoolean published,
            String userId,
            String sessionCode,
            String title,
            String requestId,
            String prompt,
            String completion,
            long start,
            boolean success,
            Throwable throwable,
            long[] tokens) {
        if (!published.compareAndSet(
                false,
                true
                                    )) {
            return;
        }
        String errorCode = ModelServiceException.UNKNOWN;
        String errorMessage = null;
        if (throwable instanceof ModelServiceException serviceException) {
            errorCode = serviceException.code();
            errorMessage = serviceException.getMessage();
        } else if (throwable != null) {
            errorMessage = throwable.getMessage();
        }
        long[] t = tokens == null
                ? new long[]{0L, 0L, 0L}
                : tokens;
        applicationEventPublisher.publishEvent(new AiConversationPersistEvent(
                userId,
                sessionCode,
                title,
                requestId,
                prompt,
                completion,
                System.currentTimeMillis() - start,
                success,
                success ? null : errorCode,
                errorMessage,
                MODEL_NAME,
                PROVIDER_CODE,
                t[0],
                t[1],
                t[2],
                !ANONYMOUS_USER_ID.equals(userId)
        ));
    }

    private boolean thinkingRequested(AiQueryRequest input) {
        if (input == null || input.forwardedProps() == null) {
            return false;
        }
        Object value = input.forwardedProps()
                            .get("thinking");
        if (value == null) {
            value = input.forwardedProps()
                         .get("enable_thinking");
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value != null && Boolean.parseBoolean(String.valueOf(value));
    }

    private String resolveUserId(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            return ANONYMOUS_USER_ID;
        }
        try {
            return jwtUtil.getUserIdFromToken(header.substring("Bearer ".length()));
        } catch (Exception exception) {
            log.warn(
                    "Ignore invalid JWT on public AI query endpoint",
                    exception
                    );
            return ANONYMOUS_USER_ID;
        }
    }

    private String lastUserText(List<AiQueryRequest.AiQueryMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return "";
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            AiQueryRequest.AiQueryMessage message = messages.get(i);
            if (message == null || !"user".equalsIgnoreCase(message.role())) {
                continue;
            }
            String text = extractText(message.content()).trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return "";
    }

    private String extractText(Object content) {
        if (content instanceof String text) {
            return text;
        }
        if (content instanceof List<?> parts) {
            StringBuilder text = new StringBuilder();
            for (Object part : parts) {
                if (part instanceof Map<?, ?> map && "text".equals(String.valueOf(map.get("type")))) {
                    text.append(map.get("text"));
                } else if (part instanceof Map<?, ?> map && map.get("text") != null) {
                    text.append(map.get("text"));
                }
            }
            return text.toString();
        }
        return content == null
                ? ""
                : String.valueOf(content);
    }

    private String blankToDefault(
            String value,
            String defaultValue) {
        return value == null || value.isBlank()
                ? defaultValue
                : value;
    }

    private String random32() {
        return UUID.randomUUID()
                   .toString()
                   .replace(
                           "-",
                           ""
                           );
    }

    private String compactId(String value) {
        if (value == null || value.isBlank()) {
            return random32();
        }
        String normalized = value.replace(
                "-",
                ""
                                         );
        return normalized.length() <= 32
                ? normalized
                : normalized.substring(
                        0,
                        32
                                      );
    }

    private String firstLine(
            String value,
            int max) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String line = value.lines()
                           .findFirst()
                           .orElse("")
                           .trim();
        return line.length() <= max
                ? line
                : line.substring(
                        0,
                        max
                                );
    }
}
