package com.overlay.overlay.user.service;

import com.overlay.overlay.user.dto.response.LoginResponse;

public interface AuthService {
  LoginResponse login(String email, String password);
  LoginResponse refreshAccessToken(String refreshToken);
  LoginResponse verifyEmail(String email, String code);
  // AuthService.java (인터페이스)
  void resendVerificationCode(String email);
}
