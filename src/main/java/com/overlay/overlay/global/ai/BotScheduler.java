package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotScheduler {

  private static final List<Long> BOT_AVATAR_IDS = List.of(1000L, 1001L, 1002L);
  private static final int MIN_POSTS_PER_DAY = 1;
  private static final int MAX_POSTS_PER_DAY = 4;
  private static final int MIN_INTERVAL_MINUTES = 30;

  private final BotPostService botPostService;
  private final Random random = new Random();

  // botAvatarId -> 오늘 예약된 시각 목록
  private final Map<Long, List<LocalDateTime>> todaySchedule = new ConcurrentHashMap<>();
  private LocalDate scheduledDate = null;

  @Scheduled(cron = "0 0 0 * * *")
  public void generateDailySchedule() {
    log.info("[BotScheduler] 오늘의 봇 스케줄 생성 시작");

    todaySchedule.clear();
    scheduledDate = LocalDate.now();

    for (Long botAvatarId : BOT_AVATAR_IDS) {
      List<LocalDateTime> times = generateRandomTimesForBot();
      todaySchedule.put(botAvatarId, times);
      log.info("[BotScheduler] botAvatarId={} 예약 시각: {}", botAvatarId, times);
    }
  }

  @Scheduled(fixedRate = 60_000)
  public void checkAndExecuteScheduledPosts() {
    if (scheduledDate == null || !scheduledDate.equals(LocalDate.now())) {
      generateDailySchedule();
    }

    LocalDateTime now = LocalDateTime.now();

    for (Long botAvatarId : BOT_AVATAR_IDS) {
      List<LocalDateTime> times = todaySchedule.get(botAvatarId);
      if (times == null) continue;

      List<LocalDateTime> toRemove = new ArrayList<>();

      for (LocalDateTime scheduledTime : times) {
        if (!now.isBefore(scheduledTime)) {
          executeBotPost(botAvatarId);
          toRemove.add(scheduledTime);
        }
      }

      times.removeAll(toRemove);
    }
  }

  private void executeBotPost(Long botAvatarId) {
    try {
      botPostService.createBotPost(botAvatarId);
    } catch (Exception e) {
      log.error("[BotScheduler] 봇 포스트 생성 실패: botAvatarId={}", botAvatarId, e);
    }
  }

  private List<LocalDateTime> generateRandomTimesForBot() {
    int postCount = MIN_POSTS_PER_DAY + random.nextInt(MAX_POSTS_PER_DAY - MIN_POSTS_PER_DAY + 1);
    List<LocalDateTime> times = new ArrayList<>();

    LocalDate today = LocalDate.now();
    int attempts = 0;

    while (times.size() < postCount && attempts < 100) {
      attempts++;
      int hour = random.nextInt(24);
      int minute = random.nextInt(60);
      LocalDateTime candidate = LocalDateTime.of(today, LocalTime.of(hour, minute));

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