package com.overlay.overlay.global.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bots")
@RequiredArgsConstructor
public class BotController {

  private final BotPostService botPostService;

  @PostMapping("/{botAvatarId}/trigger-post")
  public ResponseEntity<String> triggerPost(@PathVariable Long botAvatarId) {
    String content = botPostService.createBotPost(botAvatarId);
    return ResponseEntity.ok(content);
  }
}