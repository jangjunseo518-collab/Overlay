package com.overlay.overlay.dm.service;

import com.overlay.overlay.dm.entity.DmMessage;

public interface DmService {

  DmMessage sendToAvatar(Long userId, Long targetAvatarId, String content);

  DmMessage sendToConversation(Long userId, Long conversationId, String content);
}