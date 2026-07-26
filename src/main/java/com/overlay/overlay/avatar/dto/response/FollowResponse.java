package com.overlay.overlay.avatar.dto.response;

public record FollowResponse(
    boolean following,
    long followerCount
) {
  public static FollowResponse of(boolean following, long followerCount) {
    return new FollowResponse(following, followerCount);
  }
}