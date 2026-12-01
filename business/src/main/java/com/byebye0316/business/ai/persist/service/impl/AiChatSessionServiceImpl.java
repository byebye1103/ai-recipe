package com.byebye0316.business.ai.persist.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.business.ai.persist.convert.AiChatSessionConvert;
import com.byebye0316.business.ai.dto.AiChatSessionDto;
import com.byebye0316.business.ai.persist.entity.AiChatSession;
import com.byebye0316.business.ai.persist.mapper.AiChatSessionMapper;
import com.byebye0316.business.ai.persist.service.AiChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * AI 会话内部服务实现，只供业务流程调用。
 */
@Service
@RequiredArgsConstructor
public class AiChatSessionServiceImpl extends ServiceImpl<AiChatSessionMapper, AiChatSession>
        implements AiChatSessionService {

    private final AiChatSessionConvert aiChatSessionConvert;

    @Override
    public String resolveOrCreate(String userId, String sessionCode, String title) {
        AiChatSession exists = lambdaQuery()
                .eq(AiChatSession::getUserId, userId)
                .eq(AiChatSession::getSessionCode, sessionCode)
                .one();
        if (exists != null) {
            return exists.getId();
        }

        AiChatSession entity = aiChatSessionConvert.fromCreate(
                new AiChatSessionDto.CreateRequest(sessionCode, truncate(title, 128), null, null));
        entity.setUserId(userId);
        // bizType/summary/lastMessageTime/status/isDeleted 为空时由数据库默认值兜底
        save(entity);
        return entity.getId();
    }

    @Override
    public void touch(String sessionId, String summary) {
        lambdaUpdate()
                .eq(AiChatSession::getId, sessionId)
                .set(AiChatSession::getSummary, truncate(summary, 128))
                .set(AiChatSession::getLastMessageTime, LocalDateTime.now())
                .update();
    }

    @Override
    public boolean deleteByCode(String userId, String sessionCode) {
        AiChatSession exists = lambdaQuery()
                .eq(AiChatSession::getUserId, userId)
                .eq(AiChatSession::getSessionCode, sessionCode)
                .last("limit 1")
                .one();
        if (exists == null) {
            return false;
        }
        // isDeleted 带 @TableLogic，removeById 走逻辑删除
        return removeById(exists.getId());
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
