package com.overlay.overlay.dm.service;

import com.overlay.overlay.dm.dto.response.DmConversationResponse;
import com.overlay.overlay.dm.dto.response.DmConversationDetailResponse;
import com.overlay.overlay.dm.dto.response.DmMessageResponse;
import com.overlay.overlay.dm.entity.DmMessage;
import java.util.List;

public interface DmService {

  DmMessageResponse sendToAvatar(
      Long userId, Long targetAvatarId, String content, Long quoteCommentId, Long quotePostId);

  DmMessageResponse sendToConversation(
      Long userId, Long conversationId, String content, Long quoteCommentId, Long quotePostId);

  default DmMessageResponse sendToAvatar(
      Long userId, Long targetAvatarId, String content, Long quoteCommentId) {
    return sendToAvatar(userId, targetAvatarId, content, quoteCommentId, null);
  }

  default DmMessageResponse sendToConversation(
      Long userId, Long conversationId, String content, Long quoteCommentId) {
    return sendToConversation(userId, conversationId, content, quoteCommentId, null);
  }

  List<DmConversationResponse> getMyConversations(Long userId);

  DmConversationDetailResponse getMessages(
                              Long userId, Long conversationId,
                              Long afterId, Long beforeId, int size);

  // markRead=false면 가져와도 읽음 처리하지 않는다 (위를 보는 중 폴링용)
  DmConversationDetailResponse getMessages(
      Long userId, Long conversationId,
      Long afterId, Long beforeId, int size, boolean markRead);

  void leaveConversation(Long userId, Long conversationId);

  long getUnreadCount(Long userId);

  Long findConversationIdWith(Long userId, Long targetAvatarId);



}