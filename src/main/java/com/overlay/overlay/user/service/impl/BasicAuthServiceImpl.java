package com.overlay.overlay.user.service.impl;

import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.global.jwt.JwtUtil;
import com.overlay.overlay.global.mail.MailService;
import com.overlay.overlay.user.dto.response.LoginResponse;
import com.overlay.overlay.user.entity.RefreshToken;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.RefreshTokenRepository;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.user.service.AuthService;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicAuthServiceImpl implements AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtUtil jwtUtil;
  private final RefreshTokenRepository refreshTokenRepository;
  private final MailService mailService;

  private static final long REFRESH_TOKEN_VALID_DAYS = 14;

  @Override
  @Transactional
  public LoginResponse login(String email, String password) {
    log.info("[Auth] 로그인 요청: email={}", email);

    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new CustomException(ErrorCode.LOGIN_FAILED));

    if (!passwordEncoder.matches(password, user.getPassword())) {
      throw new CustomException(ErrorCode.LOGIN_FAILED);
    }

    if (!user.isVerified()) {
      throw new CustomException(ErrorCode.EMAIL_NOT_VERIFIED);
    }

    String accessToken = jwtUtil.createToken(user.getId());
    String refreshToken = issueRefreshToken(user);

    LoginResponse response = LoginResponse.from(accessToken, refreshToken, user.getId());

    log.info("[Auth] 로그인 완료: userId={}, email={}", user.getId(), email);

    return response;
  }

  @Override
  @Transactional
  public LoginResponse refreshAccessToken(String refreshTokenValue) {
    log.info("[Auth] 토큰 갱신 요청");

    RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenValue)
        .orElseThrow(() -> new CustomException(ErrorCode.INVALID_REFRESH_TOKEN));

    if (refreshToken.isExpired()) {
      throw new CustomException(ErrorCode.INVALID_REFRESH_TOKEN);
    }

    User user = refreshToken.getUser();
    String newAccessToken = jwtUtil.createToken(user.getId());

    log.info("[Auth] 토큰 갱신 완료: userId={}", user.getId());

    return LoginResponse.from(newAccessToken, refreshTokenValue, user.getId());
  }

  @Override
  @Transactional
  public LoginResponse verifyEmail(String email, String code) {
    log.info("[Auth] 이메일 인증 요청: email={}", email);

    String trimmedCode = code == null ? "" : code.trim();

    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    if (user.getVerificationToken() == null || !user.getVerificationToken().equals(trimmedCode)) {
      throw new CustomException(ErrorCode.INVALID_VERIFICATION_TOKEN);
    }

    user.verify();

    String accessToken = jwtUtil.createToken(user.getId());
    String refreshToken = issueRefreshToken(user);

    log.info("[Auth] 이메일 인증 및 자동 로그인 완료: userId={}", user.getId());

    return LoginResponse.from(accessToken, refreshToken, user.getId());
  }

  @Override
  @Transactional
  public void resendVerificationCode(String email) {
    log.info("[Auth] 인증코드 재발송 요청: email={}", email);

    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    if (user.isVerified()) {
      throw new CustomException(ErrorCode.ALREADY_VERIFIED);
    }

    String newCode = generateVerificationCode();
    user.updateVerificationToken(newCode);

    mailService.sendVerificationEmail(email, newCode);

    log.info("[Auth] 인증코드 재발송 완료: email={}", email);
  }

  private String generateVerificationCode() {
    Random random = new Random();
    int code = 100000 + random.nextInt(900000);
    return String.valueOf(code);
  }

  private String issueRefreshToken(User user) {
    refreshTokenRepository.deleteByUser(user);

    String tokenValue = UUID.randomUUID().toString();

    RefreshToken refreshToken = RefreshToken.builder()
        .user(user)
        .token(tokenValue)
        .expiresAt(LocalDateTime.now().plusDays(REFRESH_TOKEN_VALID_DAYS))
        .build();

    refreshTokenRepository.save(refreshToken);

    return tokenValue;
  }
}