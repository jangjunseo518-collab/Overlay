package com.overlay.overlay.avatar.controller;

import com.overlay.overlay.avatar.dto.request.BotNoteRequest;
import com.overlay.overlay.avatar.dto.response.BotNoteResponse;
import com.overlay.overlay.avatar.service.BotNoteService;
import com.overlay.overlay.global.resolver.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 내 캐릭터(avatarId)가 봇(botAvatarId)에게 남기는 소개
@RestController
@RequestMapping("/api/avatars/{avatarId}/bot-notes/{botAvatarId}")
@RequiredArgsConstructor
public class BotNoteController {

  private final BotNoteService botNoteService;

  @GetMapping
  public ResponseEntity<BotNoteResponse> get(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable Long botAvatarId
  ) {
    return ResponseEntity.ok(botNoteService.get(userId, avatarId, botAvatarId));
  }

  @PutMapping
  public ResponseEntity<BotNoteResponse> save(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable Long botAvatarId,
      @Valid @RequestBody BotNoteRequest request
  ) {
    return ResponseEntity.ok(botNoteService.save(
        userId, avatarId, botAvatarId, request.note(), request.publicAllowed()));
  }

  @DeleteMapping
  public ResponseEntity<Void> delete(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable Long botAvatarId
  ) {
    botNoteService.delete(userId, avatarId, botAvatarId);
    return ResponseEntity.noContent().build();
  }
}