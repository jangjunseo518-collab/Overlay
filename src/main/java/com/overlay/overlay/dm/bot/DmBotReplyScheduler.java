package com.overlay.overlay.dm.bot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DmBotReplyScheduler {

  private final DmBotReplyService replyService;

  // 직전 실행이 끝난 뒤 5초 후에 다시 실행한다
  @Scheduled(fixedDelay = 5_000)
  public void replyToDueConversations() {
    try {
      replyService.processDueReplies();
    } catch (Exception e) {
      log.error("[DM봇] 스케줄러 오류", e);
    }
  }
}