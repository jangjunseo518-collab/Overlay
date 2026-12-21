package com.overlay.overlay.game.core.scene;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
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
@RequestMapping("/api/game")
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class GameController {

  private final SceneService sceneService;
  private final GameZoneRepository zoneRepository;

  // 세계관 프로필 카드가 "세계 들어가기" 버튼을 보여 줄지 정할 때 쓴다
  public record GameAvailability(boolean available, String zoneCode, String zoneName) {

  }

  public record MoveRequest(String toPlace) {

  }

  @GetMapping("/worlds/{worldId}")
  public ResponseEntity<GameAvailability> availability(@PathVariable Long worldId) {
    GameAvailability result = zoneRepository.findFirstByWorldIdAndActiveTrue(worldId)
        .map(z -> new GameAvailability(true, z.getCode(), z.getName()))
        .orElse(new GameAvailability(false, null, null));
    return ResponseEntity.ok(result);
  }

  @GetMapping("/avatars/{avatarId}/zones/{zoneCode}/scene")
  public ResponseEntity<SceneResponse> scene(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable String zoneCode) {
    return ResponseEntity.ok(sceneService.scene(userId, avatarId, zoneCode, Instant.now()));
  }

  @PostMapping("/avatars/{avatarId}/zones/{zoneCode}/move")
  public ResponseEntity<SceneResponse> move(
      @CurrentUserId Long userId,
      @PathVariable Long avatarId,
      @PathVariable String zoneCode,
      @RequestBody MoveRequest request) {
    if (request == null || request.toPlace() == null || request.toPlace().isBlank()) {
      throw new CustomException(ErrorCode.GAME_MOVE_NOT_ALLOWED);
    }
    return ResponseEntity.ok(
        sceneService.move(userId, avatarId, zoneCode, request.toPlace(), Instant.now()));
  }
}