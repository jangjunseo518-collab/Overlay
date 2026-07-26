package com.overlay.overlay.user.dto.response;

public record LoginResponse(
    String accessToken,
    String refreshToken,
    Long userId) {

  public static LoginResponse from(String accessToken, String refreshToken, Long userId) {
    return new LoginResponse(accessToken, refreshToken, userId);
  }
}
