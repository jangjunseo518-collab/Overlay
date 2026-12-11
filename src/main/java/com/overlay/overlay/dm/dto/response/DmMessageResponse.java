package com.overlay.overlay.dm.dto.response;

import java.time.LocalDateTime;

public record DmMessageResponse(
    Long messageId,
    Long conversationId,
    Long senderCharacterId,   // 나간 캐릭터가 보낸 메시지면 null
    boolean mine,
    String content,
    LocalDateTime createdAt,
    DmQuoteResponse quote     // 댓글 인용이 없으면 null
) {}