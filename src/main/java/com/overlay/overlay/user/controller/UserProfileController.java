package com.overlay.overlay.user.controller;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserProfileController {

  private final UserService userService;

  @GetMapping("/me/active-avatar")
  public ResponseEntity<AvatarResponse> getActiveAvatar(@CurrentUserId Long userId) {
    AvatarResponse response = userService.getActiveAvatar(userId);
    return ResponseEntity.ok(response);
  }

  @PatchMapping("/me/active-avatar")
  public ResponseEntity<Void> changeActiveAvatar(
      @CurrentUserId Long userId,
      @RequestParam Long avatarId
  ) {
    userService.changeActiveAvatar(userId, avatarId);
    return ResponseEntity.noContent().build();
  }
}