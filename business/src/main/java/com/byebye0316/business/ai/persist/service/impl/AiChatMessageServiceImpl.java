package com.byebye0316.business.ai.persist.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.business.ai.persist.convert.AiChatMessageConvert;
import com.byebye0316.business.ai.dto.AiChatMessageDto;
import com.byebye0316.business.ai.persist.entity.AiChatMessage;
import com.byebye0316.business.ai.persist.mapper.AiChatMessageMapper;
import com.byebye0316.business.ai.persist.service.AiChatMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * AI 消息内部服务实现，只供业务流程调用。
 */
@Service
@RequiredArgsConstructor
public class AiChatMessageServiceImpl extends ServiceImpl<AiChatMessageMapper, AiChatMessage>
        implements AiChatMessageService {

    private final AiChatMessageConvert aiChatMessageConvert;

    @Override
    public Long nextSeqNo(String sessionId) {
        // 注意：必须 limit 1。MP 的 one() 不带 limit，会话消息数 >= 2 时
        // 会抛 TooManyResultsException，导致整次对话落库静默失败。
        AiChatMessage last = lambdaQuery()
                .eq(AiChatMessage::getSessionId, sessionId)
                .select(AiChatMessage::getSeqNo)
                .orderByDesc(AiChatMessage::getSeqNo)
                .last("limit 1")
                .one();
        if (last == null || last.getSeqNo() == null) {
            return 1L;
        }
        return last.getSeqNo() + 1;
    }

    @Override
    public String recordMessage(
            String sessionId,
            String userId,
            Long seqNo,
            Integer roleType,
            String content,
            String requestId,
            String modelName,
            Integer status
    ) {
        AiChatMessage entity = aiChatMessageConvert.fromCreate(
                new AiChatMessageDto.CreateRequest(
                        sessionId, userId, seqNo, roleType, null, content, null, requestId, null, modelName, status));
        // messageType/status 为空时由数据库默认值兜底
        save(entity);
        return entity.getId();
    }
}
