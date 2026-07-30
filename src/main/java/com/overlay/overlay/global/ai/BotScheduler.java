package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotScheduler {

  private static final List<Long> BOT_AVATAR_IDS = List.of(
      1000L, 1001L, 1002L, 1003L, 1004L, 1005L, 1006L, 1007L
  );
  private static final int MIN_POSTS_PER_DAY = 1;
  private static final int MAX_POSTS_PER_DAY = 3;
  private static final int MIN_INTERVAL_MINUTES = 30;

  private final BotPostService botPostService;
  private final BotScheduleRepository botScheduleRepository;
  private final Random random = new Random();



  @Scheduled(cron = "0 0 0 * * *")
  @Transactional
  public void generateDailySchedule() {
    LocalDate today = LocalDate.now();

    if (botScheduleRepository.existsByScheduledDate(today)) {
      log.info("[BotScheduler] 오늘({})의 스케줄이 이미 존재하여 생성을 건너뜁니다.", today);
      return;
    }

    log.info("[BotScheduler] 오늘의 봇 스케줄 생성 시작");

    for (Long botAvatarId : BOT_AVATAR_IDS) {
      List<LocalDateTime> times = generateRandomTimesForBot(today);

      for (LocalDateTime time : times) {
        BotSchedule schedule = BotSchedule.builder()
            .botAvatarId(botAvatarId)
            .scheduledDate(today)
            .scheduledTime(time)
            .type(BotScheduleType.POST)
            .build();
        botScheduleRepository.save(schedule);
      }

      log.info("[BotScheduler] botAvatarId={} 예약 시각: {}", botAvatarId, times);
    }
  }

  @Scheduled(fixedRate = 60_000)
  @Transactional
  public void checkAndExecuteScheduledPosts() {
    LocalDate today = LocalDate.now();

    if (!botScheduleRepository.existsByScheduledDate(today)) {
      generateDailySchedule();
    }

    LocalDateTime now = LocalDateTime.now();

    List<BotSchedule> pendingSchedules = botScheduleRepository
        .findByScheduledDateAndExecutedFalse(today);

    for (BotSchedule schedule : pendingSchedules) {
      if (schedule.getScheduledTime().isAfter(now)) {
        continue;
      }

      long minutesLate = java.time.Duration.between(schedule.getScheduledTime(), now).toMinutes();

      // 먼저 "선점"을 시도 — 이미 다른 인스턴스가 처리했다면 0을 반환하고 건너뜀
      int claimed = botScheduleRepository.claimSchedule(schedule.getId());
      if (claimed == 0) {
        continue; // 이미 다른 트랜잭션이 먼저 처리함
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

  private List<LocalDateTime> generateRandomTimesForBot(LocalDate today) {
    int postCount = MIN_POSTS_PER_DAY + random.nextInt(MAX_POSTS_PER_DAY - MIN_POSTS_PER_DAY + 1);
    List<LocalDateTime> times = new ArrayList<>();

    int attempts = 0;
    LocalDateTime now = LocalDateTime.now();

    while (times.size() < postCount && attempts < 200) {
      attempts++;
      int hour = random.nextInt(24);
      int minute = random.nextInt(60);
      LocalDateTime candidate = LocalDateTime.of(today, LocalTime.of(hour, minute));

      if (candidate.isBefore(now)) {
        continue;
      }

      boolean tooClose = times.stream()
          .anyMatch(t -> Math.abs(java.time.Duration.between(t, candidate).toMinutes()) < MIN_INTERVAL_MINUTES);

      if (!tooClose) {
        times.add(candidate);
      }
    }

    times.sort(LocalDateTime::compareTo);
    return times;
  }
}