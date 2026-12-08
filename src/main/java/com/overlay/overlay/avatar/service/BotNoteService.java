package com.overlay.overlay.avatar.service;

import com.overlay.overlay.avatar.dto.response.BotNoteResponse;

public interface BotNoteService {

  BotNoteResponse get(Long userId, Long avatarId, Long botAvatarId);

  // 없으면 만들고, 있으면 고친다
  BotNoteResponse save(Long userId, Long avatarId, Long botAvatarId,
      String note, boolean publicAllowed);

  void delete(Long userId, Long avatarId, Long botAvatarId);
}