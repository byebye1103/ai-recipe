package com.byebye0316.business.ai.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话历史专用只读 DTO。
 *
 * <p>不包含内部主键，也不提供通用 CRUD 形态。</p>
 */
public record ChatHistoryDto(
        SessionVO session,
        List<MessageVO> messages
) {
    public record SessionVO(
            String sessionCode,
            String title,
            LocalDateTime lastMessageTime
    ) {
    }

    public record MessageVO(
            String id,
            String role,
            String content,
            Long seqNo,
            LocalDateTime gmtCreate
    ) {
    }
}
