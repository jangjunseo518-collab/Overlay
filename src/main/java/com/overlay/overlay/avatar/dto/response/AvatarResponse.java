package com.overlay.overlay.avatar.dto.response;

import com.overlay.overlay.avatar.entity.Avatar;
import java.time.LocalDateTime;

public record AvatarResponse(
    Long avatarId,
    String name,
    Long worldId,
    String worldName,
    Long userId,
    String bio,
    String profileImageUrl,
    long followerCount,
    long followingCount,
    boolean isFollowing,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
  public static AvatarResponse from(
      Avatar avatar, long followerCount, long followingCount, boolean isFollowing) {
    return new AvatarResponse(
        avatar.getId(),
        avatar.getName(),
        avatar.getWorld().getId(),
        avatar.getWorld().getName(),
        avatar.getUser().getId(),
        avatar.getBio(),
        avatar.getProfileImageUrl(),
        followerCount,
        followingCount,
        isFollowing,
        avatar.getCreatedAt(),
        avatar.getUpdatedAt()
    );
  }
}