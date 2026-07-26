package com.overlay.overlay.world.controller;

import com.overlay.overlay.global.resolver.CurrentUserId;
import com.overlay.overlay.world.dto.response.WorldLikeResponse;
import com.overlay.overlay.world.service.WorldLikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/worlds")
@RequiredArgsConstructor
public class WorldLikeController {

  private final WorldLikeService worldLikeService;

  @PostMapping("/{worldId}/like")
  public ResponseEntity<WorldLikeResponse> toggleLike(
      @CurrentUserId Long userId,
      @PathVariable Long worldId
  ) {
    WorldLikeResponse response = worldLikeService.toggleLike(userId, worldId);
    return ResponseEntity.ok(response);
  }
}