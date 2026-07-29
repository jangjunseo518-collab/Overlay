package com.overlay.overlay.post.dto.response;

import com.overlay.overlay.avatar.entity.Avatar;

public record LikedAvatarResponse(
    Long avatarId,
    String name,
    String profileImageUrl,
    Long worldId,
    String worldName
) {
  public static LikedAvatarResponse from(Avatar avatar) {
    return new LikedAvatarResponse(
        avatar.getId(),
        avatar.getName(),
        avatar.getProfileImageUrl(),
        avatar.getWorld().getId(),
        avatar.getWorld().getName()
    );
  }
}