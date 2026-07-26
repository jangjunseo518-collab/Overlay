package com.overlay.overlay.avatar.controller;

import com.overlay.overlay.avatar.dto.AvatarUpdateRequest;
import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.service.AvatarService;
import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.post.dto.response.PostResponse;
import com.overlay.overlay.post.service.PostService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/avatars")
@RequiredArgsConstructor
public class AvatarController {

  private final AvatarService avatarService;
  private final PostService postService;

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<AvatarResponse> createAvatar(
      @CurrentUserId Long userId,
      @RequestParam
      @NotBlank
      @Size(min = 1, max = 30, message = "아바타의 이름은 1자 이상 30자 이하여야 합니다")
      String name,
      @RequestParam(required = false) Long worldId,
      @RequestParam(required = false)
      @Size(max = 300, message = "아바타 소개글은 300자 이하여야 합니다.")
      String bio,
      @RequestParam(required = false) MultipartFile profileImage
  ){
    AvatarResponse response = avatarService.createAvatar(userId, name, worldId, bio, profileImage);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/{avatarId}/posts")
  public ResponseEntity<List<PostResponse>> getAvatarPosts(
      @PathVariable Long avatarId,
      @CurrentUserId(required = false) Long userId
  ) {
    List<PostResponse> responses = postService.getPostsByAvatar(avatarId, userId);
    return ResponseEntity.ok(responses);
  }

  @GetMapping("/me")
  public ResponseEntity<List<AvatarResponse>> getMyAvatars(@CurrentUserId Long userId){
    List<AvatarResponse> responses = avatarService.getMyAvatars(userId);
    return ResponseEntity.status(HttpStatus.OK).body(responses);
  }

  @GetMapping("/{avatarId}")
  public ResponseEntity<AvatarResponse> getAvatar(
      @PathVariable Long avatarId,
      @CurrentUserId(required = false) Long userId
  ) {
    AvatarResponse response = avatarService.getAvatar(avatarId, userId);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/world/{worldId}")
  public ResponseEntity<List<AvatarResponse>> getAvatarsByWorld(@PathVariable Long worldId) {
    List<AvatarResponse> responses = avatarService.getAvatarsByWorld(worldId);
    return ResponseEntity.ok(responses);
  }

  @DeleteMapping("/{avatarId}/image")
  public ResponseEntity<AvatarResponse> deleteProfileImage(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId
  ) {
    AvatarResponse response = avatarService.deleteProfileImage(userId, avatarId);
    return ResponseEntity.ok(response);
  }


  @PatchMapping(value = "/{avatarId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<AvatarResponse> updateProfileImage(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @RequestParam MultipartFile profileImage
  ){
    AvatarResponse response = avatarService.updateProfileImage(userId, avatarId, profileImage);
    return ResponseEntity.status(HttpStatus.OK).body(response);
  }

  @PatchMapping("/world")
  public ResponseEntity<AvatarResponse> changeWorld(
      @CurrentUserId Long userId,
      @RequestParam Long worldId
  ) {
    AvatarResponse response = avatarService.changeWorld(userId, worldId);
    return ResponseEntity.ok(response);
  }

  @PatchMapping("/{avatarId}")
  public ResponseEntity<AvatarResponse> updateAvatar(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @Valid @RequestBody AvatarUpdateRequest request
  ){
    AvatarResponse response = avatarService.updateAvatar(userId, avatarId, request);
    return ResponseEntity.status(HttpStatus.OK).body(response);
  }


  @DeleteMapping("/{avatarId}")
  public ResponseEntity<Void> deleteAvatar(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId
  ){
    avatarService.deleteAvatar(userId, avatarId);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
  }

}
