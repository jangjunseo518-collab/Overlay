package com.overlay.overlay.dm.scheduler;

import com.overlay.overlay.dm.repository.DmConversationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class DmCleanupScheduler {

  private final DmConversationRepository conversationRepository;

  // 매일 새벽 4시 30분 (서버 시간대 기준)
  @Scheduled(cron = "0 30 4 * * *")
  @Transactional
  public void deleteDeadConversations() {
    int deleted = conversationRepository.deleteDeadConversations();
    if (deleted > 0) {
      log.info("[DM] 양쪽이 모두 없는 방 정리: {}개 삭제", deleted);
    }
  }
}