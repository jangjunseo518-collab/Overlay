package com.overlay.overlay.user.dto.response;

import com.overlay.overlay.user.entity.User;

public record UserResponse(
    Long userId,
    String email,
    String nickname
) {
  public static UserResponse from(User user) {
    return new UserResponse(user.getId(), user.getEmail(), user.getNickname());
  }
}