package com.overlay.overlay.post.dto.response;

public record LikeResponse(
    boolean liked,
    long likeCount
) {
  public static LikeResponse of(boolean liked, long likeCount) {
    return new LikeResponse(liked, likeCount);
  }
}