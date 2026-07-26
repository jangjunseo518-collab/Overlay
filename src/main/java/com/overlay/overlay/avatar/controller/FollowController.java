package com.overlay.overlay.avatar.controller;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.dto.response.FollowResponse;
import com.overlay.overlay.avatar.service.FollowService;
import com.overlay.overlay.global.resolver.CurrentUserId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/avatars")
@RequiredArgsConstructor
public class FollowController {

  private final FollowService followService;

  @PostMapping("/{avatarId}/follow")
  public ResponseEntity<FollowResponse> toggleFollow(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId
  ) {
    FollowResponse response = followService.toggleFollow(userId, avatarId);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/{avatarId}/followers")
  public ResponseEntity<List<AvatarResponse>> getFollowers(@PathVariable Long avatarId) {
    List<AvatarResponse> responses = followService.getFollowers(avatarId);
    return ResponseEntity.ok(responses);
  }

  @GetMapping("/{avatarId}/followings")
  public ResponseEntity<List<AvatarResponse>> getFollowings(@PathVariable Long avatarId) {
    List<AvatarResponse> responses = followService.getFollowings(avatarId);
    return ResponseEntity.ok(responses);
  }

}