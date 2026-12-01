package com.byebye0316.business.ai.service;

import com.byebye0316.business.ai.dto.ChatHistoryDto;
import com.byebye0316.business.ai.persist.entity.AiChatMessage;
import com.byebye0316.business.ai.persist.entity.AiChatSession;
import com.byebye0316.business.ai.persist.service.AiChatMessageService;
import com.byebye0316.business.ai.persist.service.AiChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 对话历史查询服务。
 *
 * <p>这是聊天业务专用入口；底层 session/message 仍然是内部 service，不对外暴露 CRUD。</p>
 */
@Service
@RequiredArgsConstructor
public class ChatHistoryService {

    private static final int ROLE_USER = 1;
    private static final int ROLE_ASSISTANT = 2;
    private static final int ROLE_SYSTEM = 3;
    private static final int ROLE_TOOL = 4;

    private final AiChatSessionService aiChatSessionService;
    private final AiChatMessageService aiChatMessageService;

    public ChatHistoryDto latest(String userId, int messageLimit) {
        AiChatSession session = aiChatSessionService.lambdaQuery()
                .eq(AiChatSession::getUserId, userId)
                .orderByDesc(AiChatSession::getLastMessageTime)
                .last("limit 1")
                .one();
        if (session == null) {
            return new ChatHistoryDto(null, List.of());
        }
        return toHistory(session, messageLimit);
    }

    /**
     * 会话列表：当前用户全部会话，按最后消息时间倒序。
     */
    public List<ChatHistoryDto.SessionVO> sessions(String userId, int limit) {
        List<AiChatSession> sessions = aiChatSessionService.lambdaQuery()
                .eq(AiChatSession::getUserId, userId)
                .orderByDesc(AiChatSession::getLastMessageTime)
                .last("limit " + Math.max(1, limit))
                .list();
        List<ChatHistoryDto.SessionVO> items = new ArrayList<>();
        for (AiChatSession session : sessions) {
            if (session == null || session.getSessionCode() == null) {
                continue;
            }
            items.add(new ChatHistoryDto.SessionVO(
                    session.getSessionCode(),
                    session.getTitle(),
                    session.getLastMessageTime()
            ));
        }
        return items;
    }

    /**
     * 按会话编码查询某个会话的消息，用于切换历史会话。
     */
    public ChatHistoryDto bySessionCode(String userId, String sessionCode, int messageLimit) {
        if (sessionCode == null || sessionCode.isBlank()) {
            return new ChatHistoryDto(null, List.of());
        }
        AiChatSession session = aiChatSessionService.lambdaQuery()
                .eq(AiChatSession::getUserId, userId)
                .eq(AiChatSession::getSessionCode, sessionCode)
                .last("limit 1")
                .one();
        if (session == null) {
            return new ChatHistoryDto(null, List.of());
        }
        return toHistory(session, messageLimit);
    }

    /**
     * 删除指定会话及其全部消息。
     */
    public boolean deleteSession(String userId, String sessionCode) {
        if (sessionCode == null || sessionCode.isBlank()) {
            return false;
        }
        AiChatSession session = aiChatSessionService.lambdaQuery()
                .eq(AiChatSession::getUserId, userId)
                .eq(AiChatSession::getSessionCode, sessionCode)
                .last("limit 1")
                .one();
        if (session == null) {
            return false;
        }
        aiChatMessageService.lambdaUpdate()
                .eq(AiChatMessage::getSessionId, session.getId())
                .remove();
        return aiChatSessionService.deleteByCode(userId, sessionCode);
    }

    private ChatHistoryDto toHistory(AiChatSession session, int messageLimit) {
        List<AiChatMessage> messages = aiChatMessageService.lambdaQuery()
                .eq(AiChatMessage::getSessionId, session.getId())
                .orderByAsc(AiChatMessage::getSeqNo)
                .last("limit " + Math.max(1, messageLimit))
                .list();

        List<ChatHistoryDto.MessageVO> history = new ArrayList<>();
        for (AiChatMessage message : messages) {
            if (message == null) {
                continue;
            }
            history.add(new ChatHistoryDto.MessageVO(
                    String.valueOf(message.getId()),
                    role(message.getRoleType()),
                    message.getContent() == null ? "" : message.getContent(),
                    message.getSeqNo(),
                    message.getGmtCreate()
            ));
        }

        return new ChatHistoryDto(
                new ChatHistoryDto.SessionVO(
                        session.getSessionCode(),
                        session.getTitle(),
                        session.getLastMessageTime()
                ),
                history
        );
    }

    private String role(Integer roleType) {
        if (roleType == null) {
            return "assistant";
        }
        return switch (roleType) {
            case ROLE_USER -> "user";
            case ROLE_ASSISTANT -> "assistant";
            case ROLE_SYSTEM -> "system";
            case ROLE_TOOL -> "tool";
            default -> "assistant";
        };
    }
}
