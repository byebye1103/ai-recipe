package com.byebye0316.business.ai.persist.service;

import com.byebye0316.business.ai.persist.entity.AiChatSession;
import com.baomidou.mybatisplus.spring.service.IService;

/**
 * AI 会话内部服务：只供服务端业务流程调用，不暴露 CRUD 接口。
 */
public interface AiChatSessionService extends IService<AiChatSession> {

    /**
     * 按用户 + 会话编码定位会话，不存在时创建。
     */
    String resolveOrCreate(String userId, String sessionCode, String title);

    /**
     * 更新会话摘要与最后消息时间。
     */
    void touch(String sessionId, String summary);

    /**
     * 按用户 + 会话编码删除会话（is_deleted 逻辑删除）。
     */
    boolean deleteByCode(String userId, String sessionCode);
}
