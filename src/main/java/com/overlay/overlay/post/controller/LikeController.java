package com.overlay.overlay.post.controller;

import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.post.dto.response.LikeResponse;
import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.post.dto.response.LikedAvatarResponse;
import com.overlay.overlay.post.service.LikeService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class LikeController {

  private final LikeService likeService;

  @PostMapping("/{postId}/like")
  public ResponseEntity<LikeResponse> toggleLike(
      @CurrentUserId Long userId,
      @PathVariable Long postId
  ) {
    LikeResponse response = likeService.toggleLike(userId, postId);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/{postId}/likes")
  public ResponseEntity<List<LikedAvatarResponse>> getLikedAvatars(@PathVariable Long postId) {
    List<LikedAvatarResponse> response = likeService.getLikedAvatars(postId);
    return ResponseEntity.ok(response);
  }
}