package com.byebye0316.core.notification.sse;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 通知 SSE 连接注册表：userId → 在线连接列表。
 *
 * <p>连接生命周期由 Spring MVC 管理；这里只负责注册、心跳保活与推送。
 * 同一用户多标签页各自持有连接，推送时全部触达。</p>
 */
@Slf4j
@Component
public class NotificationSseRegistry {

    private static final long HEARTBEAT_SECONDS = 25;

    private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ScheduledExecutorService heartbeat = new ScheduledThreadPoolExecutor(1, r -> {
        Thread thread = new Thread(r, "sse-heartbeat");
        thread.setDaemon(true);
        return thread;
    });

    @PostConstruct
    public void start() {
        heartbeat.scheduleAtFixedRate(this::pingAll, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void stop() {
        heartbeat.shutdownNow();
    }

    /** 注册在线连接，返回的 emitter 由 MVC 容器持有并响应。 */
    public SseEmitter register(String userId) {
        SseEmitter emitter = new SseEmitter(0L);
        List<SseEmitter> list = emitters.computeIfAbsent(userId, key -> new CopyOnWriteArrayList<>());
        list.add(emitter);
        Runnable cleanup = () -> list.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(throwable -> cleanup.run());
        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException exception) {
            list.remove(emitter);
        }
        return emitter;
    }

    /** 向用户的全部在线连接推送一条通知（JSON 字符串）。 */
    public void push(String userId, Object payload) {
        List<SseEmitter> list = emitters.get(userId);
        if (list == null || list.isEmpty()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (IOException exception) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name("notification").data(json));
            } catch (IOException | IllegalStateException exception) {
                // 连接已断开：清理后由前端重连
                list.remove(emitter);
            }
        }
    }

    private void pingAll() {
        for (List<SseEmitter> list : emitters.values()) {
            for (SseEmitter emitter : list) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException exception) {
                    list.remove(emitter);
                }
            }
        }
    }
}
