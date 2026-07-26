package com.overlay.overlay.world.dto.response;

public record WorldLikeResponse(
    boolean liked,
    long likeCount
) {
  public static WorldLikeResponse of(boolean liked, long likeCount) {
    return new WorldLikeResponse(liked, likeCount);
  }
}