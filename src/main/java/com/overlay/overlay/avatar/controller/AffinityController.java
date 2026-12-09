package com.overlay.overlay.avatar.controller;

import com.overlay.overlay.avatar.dto.response.AffinityStatusResponse;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.global.resolver.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 내 캐릭터(avatarId)와 봇(botAvatarId)의 호감도 단계
@RestController
@RequestMapping("/api/avatars/{avatarId}/affinity/{botAvatarId}")
@RequiredArgsConstructor
public class AffinityController {

  private final AffinityService affinityService;

  @GetMapping
  public ResponseEntity<AffinityStatusResponse> get(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable Long botAvatarId
  ) {
    return ResponseEntity.ok(affinityService.getStatus(userId, avatarId, botAvatarId));
  }
}