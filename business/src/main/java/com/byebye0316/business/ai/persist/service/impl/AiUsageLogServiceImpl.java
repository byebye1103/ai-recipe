package com.byebye0316.business.ai.persist.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.business.ai.persist.convert.AiUsageLogConvert;
import com.byebye0316.business.ai.dto.AiUsageLogDto;
import com.byebye0316.business.ai.persist.entity.AiUsageLog;
import com.byebye0316.business.ai.persist.mapper.AiUsageLogMapper;
import com.byebye0316.business.ai.persist.service.AiUsageLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * AI 调用记录内部服务实现，只供业务流程调用。
 */
@Service
@RequiredArgsConstructor
public class AiUsageLogServiceImpl
        extends ServiceImpl<AiUsageLogMapper, AiUsageLog>
        implements AiUsageLogService {

    private final AiUsageLogConvert aiUsageLogConvert;

    @Override
    public String recordUsage(
            String userId,
            String sessionId,
            String messageId,
            String requestId,
            String providerCode,
            String modelName,
            Integer callType,
            Long promptTokens,
            Long completionTokens,
            Long totalTokens,
            Long latencyMs,
            Integer status,
            String errorCode,
            String errorMessage) {

        AiUsageLog entity = aiUsageLogConvert.fromCreate(new AiUsageLogDto.CreateRequest(
                userId,
                sessionId,
                messageId,
                null,
                requestId,
                providerCode,
                modelName,
                null,
                null,
                null,
                null,
                latencyMs,
                status,
                errorCode,
                errorMessage
        ));
        entity.setTotalTokens(totalTokens == null
                                      ? (entity.getPromptTokens() == null
                ? 0L
                : entity.getPromptTokens()) + (entity.getCompletionTokens() == null
                ? 0L
                : entity.getCompletionTokens())
                                      : totalTokens);
        save(entity);
        return entity.getId();
    }
}
