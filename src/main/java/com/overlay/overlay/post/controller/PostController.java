package com.overlay.overlay.post.controller;

import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.post.dto.PostUpdateRequest;
import com.overlay.overlay.post.dto.response.PostResponse;
import com.overlay.overlay.post.service.PostService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.Mapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

  private final PostService postService;

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<PostResponse> createPost(
      @CurrentUserId Long userId,
      @RequestParam String content,
      @RequestParam(required = false) MultipartFile image
  ) {
    PostResponse response = postService.createPost(userId, content, image);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/feed/global")
  public ResponseEntity<Page<PostResponse>> getGlobalFeed(
      @CurrentUserId(required = false) Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size
  ) {
    Page<PostResponse> responses = postService.getGlobalFeed(userId, page, size);
    return ResponseEntity.ok(responses);
  }

  @GetMapping("/feed/worlds/{worldId}")
  public ResponseEntity<List<PostResponse>> getWorldFeed(
      @PathVariable Long worldId,
      @CurrentUserId(required = false) Long userId
  ) {
    List<PostResponse> responses = postService.getWorldFeed(worldId, userId);
    return ResponseEntity.ok(responses);
  }

  @PatchMapping("/{postId}")
  public ResponseEntity<PostResponse> postUpdate(
      @CurrentUserId Long userId,
      @PathVariable Long postId,
      @Valid @RequestBody PostUpdateRequest request
  ){
    PostResponse response = postService.updatePost(userId, postId, request);
    return ResponseEntity.status(HttpStatus.OK).body(response);
  }

  @DeleteMapping("/{postId}")
  public ResponseEntity<Void> deletePost(
      @CurrentUserId Long userId,
      @PathVariable Long postId
  ){
    postService.deletePost(userId, postId);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
  }



}
