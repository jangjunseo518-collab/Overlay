package com.overlay.overlay.post.dto.response;

import com.overlay.overlay.post.entity.Post;
import java.time.LocalDateTime;

public record PostResponse(
    Long postId,
    Long characterId,
    String characterName,
    String characterProfileImageUrl,
    Long userId,          // ← 추가
    Long worldId,
    String worldName,
    String content,
    String imageUrl,
    long likeCount,
    boolean liked,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
  public static PostResponse from(Post post, long likeCount, boolean liked) {
    return new PostResponse(
        post.getId(),
        post.getAvatar().getId(),
        post.getAvatar().getName(),
        post.getAvatar().getProfileImageUrl(),
        post.getAvatar().getUser().getId(),   // ← 추가
        post.getAvatar().getWorld().getId(),
        post.getAvatar().getWorld().getName(),
        post.getContent(),
        post.getImageUrl(),
        likeCount,
        liked,
        post.getCreatedAt(),
        post.getUpdatedAt()
    );
  }
}