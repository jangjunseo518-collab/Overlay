package com.overlay.overlay.post.dto.response;

import com.overlay.overlay.post.entity.Comment;
import java.time.LocalDateTime;
import java.util.List;

public record CommentResponse(
    Long commentId,
    Long avatarId,
    String avatarName,
    String avatarProfileImageUrl,
    Long userId,      // ← 추가
    String content,
    long likeCount,
    boolean liked,
    List<CommentResponse> replies,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
  public static CommentResponse from(Comment comment, long likeCount, boolean liked, List<CommentResponse> replies) {
    return new CommentResponse(
        comment.getId(),
        comment.getAvatar().getId(),
        comment.getAvatar().getName(),
        comment.getAvatar().getProfileImageUrl(),
        comment.getAvatar().getUser().getId(),   // ← 추가
        comment.getContent(),
        likeCount,
        liked,
        replies,
        comment.getCreatedAt(),
        comment.getUpdatedAt()
    );
  }
}
