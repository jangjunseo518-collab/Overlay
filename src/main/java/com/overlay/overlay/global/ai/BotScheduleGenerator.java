package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class BotScheduleGenerator {

  private static final List<Long> BOT_AVATAR_IDS = List.of(
      1000L, 1001L, 1002L, 1003L, 1004L, 1005L, 1006L, 1007L
  );

  private static final int MIN_POSTS_PER_DAY = 6;
  private static final int MAX_POSTS_PER_DAY = 10;
  private static final int POST_MIN_INTERVAL_MINUTES = 30;

  private static final int MIN_USER_COMMENT_PER_DAY = 9;
  private static final int MAX_USER_COMMENT_PER_DAY = 12;
  private static final int MIN_BOT_COMMENT_PER_DAY = 10;
  private static final int MAX_BOT_COMMENT_PER_DAY = 20;
  private static final int REPLY_TO_USER_PER_DAY = 10;
  private static final int REPLY_TO_BOT_PER_DAY = 20;
  private static final int BOT_LIKE_PER_DAY = 40;
  private static final int USER_LIKE_PER_DAY = 40;
  private static final int COMMENT_MIN_INTERVAL_MINUTES = 10;

  private final BotScheduleRepository botScheduleRepository;
  private final Random random = new Random();

  public BotScheduleGenerator(BotScheduleRepository botScheduleRepository) {
    this.botScheduleRepository = botScheduleRepository;
  }

  @Transactional
  public void generatePostScheduleIfAbsent() {
    LocalDate today = LocalDate.now();

    if (botScheduleRepository.existsByScheduledDateAndType(today, BotScheduleType.POST)) {
      log.info("[BotScheduleGenerator] 오늘({})의 POST 스케줄이 이미 존재하여 생성을 건너뜁니다.", today);
      return;
    }

    log.info("[BotScheduleGenerator] 오늘의 POST 스케줄 생성 시작");

    for (Long botAvatarId : BOT_AVATAR_IDS) {
      int postCount = MIN_POSTS_PER_DAY
          + random.nextInt(MAX_POSTS_PER_DAY - MIN_POSTS_PER_DAY + 1);
      List<LocalDateTime> times = generateRandomTimes(today, postCount, POST_MIN_INTERVAL_MINUTES);
      saveSchedules(botAvatarId, today, BotScheduleType.POST, times);

      log.info("[BotScheduleGenerator] botAvatarId={} POST 예약 시각: {}", botAvatarId, times);
    }
  }

  @Transactional
  public void generateCommentScheduleIfAbsent() {
    LocalDate today = LocalDate.now();

    if (botScheduleRepository.existsByScheduledDateAndType(today, BotScheduleType.USER_COMMENT)) {
      log.info("[BotScheduleGenerator] 오늘({})의 댓글 스케줄이 이미 존재하여 생성을 건너뜁니다.", today);
      return;
    }

    log.info("[BotScheduleGenerator] 오늘의 댓글/답글/좋아요 스케줄 생성 시작");

    for (Long botAvatarId : BOT_AVATAR_IDS) {
      saveSchedules(botAvatarId, today, BotScheduleType.USER_COMMENT,
          generateRandomTimes(today, randomCount(MIN_USER_COMMENT_PER_DAY, MAX_USER_COMMENT_PER_DAY), COMMENT_MIN_INTERVAL_MINUTES));
      saveSchedules(botAvatarId, today, BotScheduleType.BOT_COMMENT,
          generateRandomTimes(today, randomCount(MIN_BOT_COMMENT_PER_DAY, MAX_BOT_COMMENT_PER_DAY), COMMENT_MIN_INTERVAL_MINUTES));
      saveSchedules(botAvatarId, today, BotScheduleType.REPLY_TO_USER,
          generateRandomTimes(today, REPLY_TO_USER_PER_DAY, COMMENT_MIN_INTERVAL_MINUTES));
      saveSchedules(botAvatarId, today, BotScheduleType.REPLY_TO_BOT,
          generateRandomTimes(today, REPLY_TO_BOT_PER_DAY, COMMENT_MIN_INTERVAL_MINUTES));
      saveSchedules(botAvatarId, today, BotScheduleType.BOT_LIKE,
          generateRandomTimes(today, BOT_LIKE_PER_DAY, COMMENT_MIN_INTERVAL_MINUTES));
      saveSchedules(botAvatarId, today, BotScheduleType.USER_LIKE,
          generateRandomTimes(today, USER_LIKE_PER_DAY, COMMENT_MIN_INTERVAL_MINUTES));
    }
  }

  private void saveSchedules(Long botAvatarId, LocalDate today, BotScheduleType type, List<LocalDateTime> times) {
    for (LocalDateTime time : times) {
      BotSchedule schedule = BotSchedule.builder()
          .botAvatarId(botAvatarId)
          .scheduledDate(today)
          .scheduledTime(time)
          .type(type)
          .build();
      botScheduleRepository.save(schedule);
    }

    log.info("[BotScheduleGenerator] botAvatarId={}, type={}, 예약 시각: {}", botAvatarId, type, times);
  }

  private int randomCount(int min, int max) {
    if (max <= min) return min;
    return min + random.nextInt(max - min + 1);
  }

  private List<LocalDateTime> generateRandomTimes(LocalDate today, int count, int minIntervalMinutes) {
    List<LocalDateTime> times = new ArrayList<>();
    int attempts = 0;
    LocalDateTime now = LocalDateTime.now();

    while (times.size() < count && attempts < 200) {
      attempts++;
      int hour = random.nextInt(24);
      int minute = random.nextInt(60);
      LocalDateTime candidate = LocalDateTime.of(today, LocalTime.of(hour, minute));

      if (candidate.isBefore(now)) {
        continue;
      }

      boolean tooClose = times.stream()
          .anyMatch(t -> Math.abs(java.time.Duration.between(t, candidate).toMinutes()) < minIntervalMinutes);

      if (!tooClose) {
        times.add(candidate);
      }
    }

    times.sort(LocalDateTime::compareTo);
    return times;
  }
}