package com.overlay.overlay.game.core.chat;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.global.resolver.CurrentUserId;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 게임 기능이 꺼져 있으면 이 컨트롤러 자체가 만들어지지 않는다 (요청은 404)
@RestController
@RequestMapping("/api/game/avatars/{avatarId}/zones/{zoneCode}/npcs/{npcCode}/chat")
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class NpcChatController {

  public record SendRequest(String message) {

  }

  private final NpcChatService chatService;

  // 대화창을 열 때: 남은 횟수와 최근 대화
  @GetMapping
  public ResponseEntity<NpcChatService.ChatState> state(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable String zoneCode,
      @PathVariable String npcCode) {
    return ResponseEntity.ok(
        chatService.state(userId, avatarId, zoneCode, npcCode, Instant.now()));
  }

  // 말 보내기
  @PostMapping
  public ResponseEntity<NpcChatService.ChatReply> send(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable String zoneCode,
      @PathVariable String npcCode,
      @RequestBody SendRequest request) {
    String message = request == null ? null : request.message();
    return ResponseEntity.ok(
        chatService.send(userId, avatarId, zoneCode, npcCode, message, Instant.now()));
  }
}