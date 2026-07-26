package com.overlay.overlay.post.dto.response;

public record CommentLikeResponse(
    boolean liked,
    long likeCount
) {
  public static CommentLikeResponse of(boolean liked, long likeCount) {
    return new CommentLikeResponse(liked, likeCount);
  }
}