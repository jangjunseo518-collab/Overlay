package com.overlay.overlay.post.controller;

import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.post.dto.CommentCreateRequest;
import com.overlay.overlay.post.dto.CommentUpdateRequest;
import com.overlay.overlay.post.dto.response.CommentResponse;
import com.overlay.overlay.post.service.CommentService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class CommentController {

  private final CommentService commentService;

  @PostMapping("/{postId}/comments")
  public ResponseEntity<CommentResponse> createComment(
      @CurrentUserId Long userId,
      @PathVariable Long postId,
      @Valid @RequestBody CommentCreateRequest request
  ) {
    CommentResponse response = commentService.createComment(
        userId, postId, request.parentCommentId(), request.content());
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/{postId}/comments")
  public ResponseEntity<List<CommentResponse>> getComments(
      @PathVariable Long postId,
      @CurrentUserId(required = false) Long userId
  ) {
    List<CommentResponse> responses = commentService.getComments(postId, userId);
    return ResponseEntity.ok(responses);
  }

  @PatchMapping("/comments/{commentId}")
  public ResponseEntity<CommentResponse> updateComment(
      @CurrentUserId Long userId,
      @PathVariable Long commentId,
      @Valid @RequestBody CommentUpdateRequest request
  ) {
    CommentResponse response = commentService.updateComment(userId, commentId, request.content());
    return ResponseEntity.ok(response);
  }

  @DeleteMapping("/comments/{commentId}")
  public ResponseEntity<Void> deleteComment(
      @CurrentUserId Long userId,
      @PathVariable Long commentId
  ) {
    commentService.deleteComment(userId, commentId);
    return ResponseEntity.noContent().build();
  }
}