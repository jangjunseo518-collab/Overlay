package com.overlay.overlay.avatar.dto.response;

import com.overlay.overlay.avatar.entity.BotNote;

public record BotNoteResponse(
    Long botAvatarId,
    String note,          // 아직 쓰지 않았으면 null
    boolean publicAllowed
) {

  public static BotNoteResponse from(BotNote n) {
    return new BotNoteResponse(n.getBotAvatarId(), n.getNote(), n.isPublicAllowed());
  }

  public static BotNoteResponse empty(Long botAvatarId) {
    return new BotNoteResponse(botAvatarId, null, false);
  }
}