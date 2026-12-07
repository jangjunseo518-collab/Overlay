package com.overlay.overlay.dm.service;

import com.overlay.overlay.dm.dto.response.DmConversationResponse;
import com.overlay.overlay.dm.dto.response.DmConversationDetailResponse;
import com.overlay.overlay.dm.dto.response.DmMessageResponse;
import com.overlay.overlay.dm.entity.DmMessage;
import java.util.List;

public interface DmService {

  DmMessageResponse sendToAvatar(Long userId, Long targetAvatarId, String content);

  DmMessageResponse sendToConversation(Long userId, Long conversationId, String content);

  List<DmConversationResponse> getMyConversations(Long userId);

  DmConversationDetailResponse getMessages(
                              Long userId, Long conversationId,
                              Long afterId, Long beforeId, int size);

  void leaveConversation(Long userId, Long conversationId);

  long getUnreadCount(Long userId);

  Long findConversationIdWith(Long userId, Long targetAvatarId);

}