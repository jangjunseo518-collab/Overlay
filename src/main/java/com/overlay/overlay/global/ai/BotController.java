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
  private final BotCommentService botCommentService;
  private final BotLikeService botLikeService;

  @PostMapping("/{botAvatarId}/trigger-post")
  public ResponseEntity<String> triggerPost(@PathVariable Long botAvatarId) {
    String content = botPostService.createBotPost(botAvatarId);
    return ResponseEntity.ok(content);
  }

  @PostMapping("/{botAvatarId}/trigger-user-comment")
  public ResponseEntity<String> triggerUserComment(@PathVariable Long botAvatarId) {
    botCommentService.createUserPostComment(botAvatarId);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{botAvatarId}/trigger-bot-comment/{worldId}")
  public ResponseEntity<String> triggerBotComment(
      @PathVariable Long botAvatarId, @PathVariable Long worldId) {
    botCommentService.createBotComment(botAvatarId, worldId);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{botAvatarId}/trigger-reply-user")
  public ResponseEntity<Void> triggerReplyToUser(@PathVariable Long botAvatarId) {
    botCommentService.createReplyToUser(botAvatarId);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{botAvatarId}/trigger-reply-bot")
  public ResponseEntity<Void> triggerReplyToBot(@PathVariable Long botAvatarId) {
    botCommentService.createReplyToBot(botAvatarId);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{botAvatarId}/trigger-bot-like")
  public ResponseEntity<Void> triggerBotLike(@PathVariable Long botAvatarId) {
    botLikeService.tryLikeBotPost(botAvatarId);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{botAvatarId}/trigger-user-like")
  public ResponseEntity<Void> triggerUserLike(@PathVariable Long botAvatarId) {
    botLikeService.likeUserPost(botAvatarId);
    return ResponseEntity.ok().build();
  }

}