package com.overlay.overlay.world.controller;

import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.world.dto.WorldCreateRequest;
import com.overlay.overlay.world.dto.WorldUpdateRequest;
import com.overlay.overlay.world.dto.response.WorldListResponse;
import com.overlay.overlay.world.dto.response.WorldResponse;
import com.overlay.overlay.world.service.WorldService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/worlds")
@RequiredArgsConstructor
public class WorldController {

  private final WorldService worldService;

  @PostMapping
  public ResponseEntity<WorldResponse> createWorld(
      @CurrentUserId Long userId,
      @Valid @RequestBody WorldCreateRequest request) {
    WorldResponse response = worldService.createWorld(userId, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);

  }

  @GetMapping
  public ResponseEntity<WorldListResponse> getWorldList(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size
  ) {
    WorldListResponse response = worldService.getWorldList(page, size);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/{worldId}")
  public ResponseEntity<WorldResponse> getWorld(
      @PathVariable Long worldId,
      @CurrentUserId(required = false) Long userId
  ) {
    WorldResponse response = worldService.getWorld(worldId, userId);
    return ResponseEntity.ok(response);
  }

  @PatchMapping(value = "/{worldId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<WorldResponse> updateCoverImage(
      @CurrentUserId Long userId,
      @PathVariable Long worldId,
      @RequestParam MultipartFile coverImage
  ) {
    WorldResponse response = worldService.updateCoverImage(userId, worldId, coverImage);
    return ResponseEntity.ok(response);
  }

  @PatchMapping(value = "/{worldId}/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<WorldResponse> updateProfileImage(
      @CurrentUserId Long userId,
      @PathVariable Long worldId,
      @RequestParam MultipartFile profileImage
  ) {
    WorldResponse response = worldService.updateProfileImage(userId, worldId, profileImage);
    return ResponseEntity.ok(response);
  }

  @PatchMapping("/{worldId}")
  public ResponseEntity<WorldResponse> updateWorld(
      @CurrentUserId Long userId,
      @PathVariable Long worldId,
      @Valid @RequestBody WorldUpdateRequest request
  ) {
    WorldResponse response = worldService.updateWorld(userId, worldId, request);

  return ResponseEntity.status(HttpStatus.OK).body(response);
  }

  @DeleteMapping("/{worldId}")
  public ResponseEntity<Void> deleteWorld(
      @CurrentUserId Long userId,
      @PathVariable Long worldId) {

    worldService.deleteWorld(userId, worldId);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).build();

  }


}
