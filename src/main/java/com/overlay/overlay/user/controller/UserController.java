package com.overlay.overlay.user.controller;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.user.dto.DeleteAccountRequest;
import com.overlay.overlay.user.dto.LoginRequest;
import com.overlay.overlay.user.dto.RefreshTokenRequest;
import com.overlay.overlay.user.dto.SignUpRequest;
import com.overlay.overlay.user.dto.VerifyEmailRequest;
import com.overlay.overlay.user.dto.response.LoginResponse;
import com.overlay.overlay.user.dto.response.SignUpResponse;
import com.overlay.overlay.user.dto.response.UserResponse;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.service.AuthService;
import com.overlay.overlay.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;
  private final AuthService authService;

  @PostMapping("/signup")
  public ResponseEntity<SignUpResponse> signup(@Valid @RequestBody SignUpRequest request){
    User user = userService.signUp(request.email(), request.password(), request.nickname());
    SignUpResponse response = SignUpResponse.from(user);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PostMapping("/verify")
  public ResponseEntity<LoginResponse> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
    LoginResponse response = authService.verifyEmail(request.email(), request.code());
    return ResponseEntity.ok(response);
  }

  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    LoginResponse response = authService.login(request.email(), request.password());
    return ResponseEntity.status(HttpStatus.OK).body(response);
  }

  @PostMapping("/resend-code")
  public ResponseEntity<Void> resendVerificationCode(@RequestParam String email) {
    authService.resendVerificationCode(email);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/refresh")
  public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
    LoginResponse response = authService.refreshAccessToken(request.refreshToken());
    return ResponseEntity.ok(response);
  }

  @GetMapping("/me")
  public ResponseEntity<UserResponse> getMe(@CurrentUserId Long userId) {
    UserResponse response = userService.getMe(userId);
    return ResponseEntity.ok(response);
  }

  @DeleteMapping("/me")
  public ResponseEntity<Void> deleteAccount(
      @CurrentUserId Long userId,
      @Valid @RequestBody DeleteAccountRequest request
  ) {
    userService.deleteAccount(userId, request.password());
    return ResponseEntity.noContent().build();
  }


}
