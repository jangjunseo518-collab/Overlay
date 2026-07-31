package com.overlay.overlay.global.ai;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotScheduler {

  private final BotPostService botPostService;
  private final BotScheduleRepository botScheduleRepository;
  private final BotScheduleGenerator botScheduleGenerator;
  private final BotScheduleClaimer claimer;

  @Scheduled(cron = "0 0 0 * * *")
  public void generateDailySchedule() {
    botScheduleGenerator.generatePostScheduleIfAbsent();
  }

  @Scheduled(fixedDelay = 60_000)
  public void checkAndExecuteScheduledPosts() {
    LocalDate today = LocalDate.now();

    if (!botScheduleRepository.existsByScheduledDateAndType(today, BotScheduleType.POST)) {
      botScheduleGenerator.generatePostScheduleIfAbsent();
    }

    LocalDateTime now = LocalDateTime.now();

    List<BotSchedule> pendingSchedules = botScheduleRepository
        .findByScheduledDateAndExecutedFalseAndTypeIn(today, List.of(BotScheduleType.POST));

    for (BotSchedule schedule : pendingSchedules) {
      if (schedule.getScheduledTime().isAfter(now)) {
        continue;
      }

      long minutesLate = Duration.between(schedule.getScheduledTime(), now).toMinutes();

      if (!claimer.claim(schedule.getId(), BotScheduleType.POST)) {
        continue;
      }

      if (minutesLate > 5) {
        log.info("[BotScheduler] 지연된 예약 스킵: botAvatarId={}, 예정={}, 현재={}",
            schedule.getBotAvatarId(), schedule.getScheduledTime(), now);
      } else {
        executeBotPost(schedule.getBotAvatarId());
      }
    }
  }

  private void executeBotPost(Long botAvatarId) {
    try {
      botPostService.createBotPost(botAvatarId);
    } catch (Exception e) {
      log.error("[BotScheduler] 봇 포스트 생성 실패: botAvatarId={}", botAvatarId, e);
    }
  }
}