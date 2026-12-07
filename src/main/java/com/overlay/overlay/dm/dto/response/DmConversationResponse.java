package com.overlay.overlay.dm.dto.response;

import java.time.LocalDateTime;

public record DmConversationResponse(
    Long conversationId,
    Long partnerCharacterId,        // 삭제된 캐릭터면 null
    String partnerName,             // 삭제된 캐릭터면 "알 수 없음"
    String partnerProfileImageUrl,
    boolean partnerLeft,            // 상대가 나갔거나 삭제됨 (전송 불가 안내용)
    String lastMessage,
    boolean lastMessageMine,
    LocalDateTime lastMessageAt,
    long unreadCount
) {}