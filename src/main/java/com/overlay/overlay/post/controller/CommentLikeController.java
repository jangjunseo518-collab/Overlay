package com.overlay.overlay.post.controller;

import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.post.dto.response.CommentLikeResponse;
import com.overlay.overlay.post.service.CommentLikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts/comments")
@RequiredArgsConstructor
public class CommentLikeController {

  private final CommentLikeService commentLikeService;

  @PostMapping("/{commentId}/like")
  public ResponseEntity<CommentLikeResponse> toggleLike(
      @CurrentUserId Long userId,
      @PathVariable Long commentId
  ) {
    CommentLikeResponse response = commentLikeService.toggleLike(userId, commentId);
    return ResponseEntity.ok(response);
  }
}