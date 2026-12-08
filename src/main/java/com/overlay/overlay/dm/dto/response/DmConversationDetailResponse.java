package com.overlay.overlay.dm.dto.response;

import java.util.List;

public record DmConversationDetailResponse(
    Long conversationId,
    Long partnerCharacterId,       // 삭제된 캐릭터면 null
    String partnerName,
    String partnerProfileImageUrl,
    boolean partnerLeft,
    long partnerLastReadId,        // 내 메시지 중 이 ID 이하는 "읽음"
    boolean hasMoreOlder,          // 위로 더 불러올 메시지가 있는지
    List<DmMessageResponse> messages   // 오래된 순
) {}