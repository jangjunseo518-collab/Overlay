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
public class BotCommentScheduler {

  private static final List<Long> BOT_AVATAR_IDS = List.of(
      1000L, 1001L, 1002L, 1003L, 1004L, 1005L, 1006L, 1007L
  );

  // 각 봇의 소속 세계관 (봇 간 댓글의 same/other world 판단에 필요)
  private static final java.util.Map<Long, Long> WORLD_ID_BY_AVATAR_ID = java.util.Map.of(
      1000L, 1L, 1001L, 1L, 1002L, 1L,           // Crossing Lane
      1003L, 2L, 1004L, 2L, 1005L, 2L,           // 아스텔사가
      1006L, 3L, 1007L, 3L                        // 마법생물 국립차원
  );

  private static final int MIN_USER_COMMENT_PER_DAY = 9;
  private static final int MAX_USER_COMMENT_PER_DAY = 12;
  private static final int MIN_BOT_COMMENT_PER_DAY = 8;
  private static final int MAX_BOT_COMMENT_PER_DAY = 12;
  private static final int REPLY_TO_USER_PER_DAY = 10;
  private static final int REPLY_TO_BOT_PER_DAY = 16;
  private static final int MIN_INTERVAL_MINUTES = 15;

  private static final int BOT_LIKE_PER_DAY = 40;
  private static final int USER_LIKE_PER_DAY = 40;

  private final BotLikeService botLikeService;  // 생성자 주입 추가 (RequiredArgsConstructor가 자동 처리)

  private final BotCommentService botCommentService;
  private final BotScheduleRepository botScheduleRepository;
  private final Random random = new Random();

  private static final List<BotScheduleType> COMMENT_TYPES = List.of(
      BotScheduleType.USER_COMMENT,
      BotScheduleType.BOT_COMMENT,
      BotScheduleType.REPLY_TO_USER,
      BotScheduleType.REPLY_TO_BOT,
      BotScheduleType.BOT_LIKE,
      BotScheduleType.USER_LIKE
  );


  @Transactional
  public void generateDailySchedule() {
    LocalDate today = LocalDate.now();

    if (botScheduleRepository.existsByScheduledDateAndType(today, BotScheduleType.USER_COMMENT)) {
      log.info("[BotCommentScheduler] 오늘({})의 댓글 스케줄이 이미 존재하여 생성을 건너뜁니다.", today);
      return;
    }

    log.info("[BotCommentScheduler] 오늘의 댓글/답글/좋아요 스케줄 생성 시작");

    for (Long botAvatarId : BOT_AVATAR_IDS) {
      saveSchedules(botAvatarId, today, BotScheduleType.USER_COMMENT,
          randomCount(MIN_USER_COMMENT_PER_DAY, MAX_USER_COMMENT_PER_DAY));
      saveSchedules(botAvatarId, today, BotScheduleType.BOT_COMMENT,
          randomCount(MIN_BOT_COMMENT_PER_DAY, MAX_BOT_COMMENT_PER_DAY));
      saveSchedules(botAvatarId, today, BotScheduleType.REPLY_TO_USER, REPLY_TO_USER_PER_DAY);
      saveSchedules(botAvatarId, today, BotScheduleType.REPLY_TO_BOT, REPLY_TO_BOT_PER_DAY);
      saveSchedules(botAvatarId, today, BotScheduleType.BOT_LIKE, BOT_LIKE_PER_DAY);
      saveSchedules(botAvatarId, today, BotScheduleType.USER_LIKE, USER_LIKE_PER_DAY);
    }
  }

  @Scheduled(fixedRate = 60_000)
  @Transactional
  public void checkAndExecuteScheduledComments() {
    LocalDate today = LocalDate.now();

    if (!botScheduleRepository.existsByScheduledDateAndType(today, BotScheduleType.USER_COMMENT)) {
      generateDailySchedule();
    }

    LocalDateTime now = LocalDateTime.now();

    List<BotSchedule> pendingSchedules = botScheduleRepository
        .findByScheduledDateAndExecutedFalseAndTypeIn(today, COMMENT_TYPES);

    for (BotSchedule schedule : pendingSchedules) {
      if (schedule.getScheduledTime().isAfter(now)) {
        continue;
      }

      long minutesLate = java.time.Duration.between(schedule.getScheduledTime(), now).toMinutes();

      int claimed = botScheduleRepository.claimSchedule(schedule.getId());
      if (claimed == 0) {
        continue;
      }

      if (minutesLate > 5) {
        log.info("[BotCommentScheduler] 지연된 예약 스킵: botAvatarId={}, type={}",
            schedule.getBotAvatarId(), schedule.getType());
        continue;
      }

      executeSchedule(schedule);
    }
  }

  private void executeSchedule(BotSchedule schedule) {
    Long botAvatarId = schedule.getBotAvatarId();
    try {
      switch (schedule.getType()) {
        case USER_COMMENT -> botCommentService.createUserPostComment(botAvatarId);
        case BOT_COMMENT -> {
          Long worldId = WORLD_ID_BY_AVATAR_ID.get(botAvatarId);
          botCommentService.createBotComment(botAvatarId, worldId);
        }
        case REPLY_TO_USER -> botCommentService.createReplyToUser(botAvatarId);
        case REPLY_TO_BOT -> botCommentService.createReplyToBot(botAvatarId);
        case BOT_LIKE -> botLikeService.tryLikeBotPost(botAvatarId);
        case USER_LIKE -> botLikeService.likeUserPost(botAvatarId);
        default -> log.warn("[BotCommentScheduler] 알 수 없는 타입: {}", schedule.getType());
      }
    } catch (Exception e) {
      log.error("[BotCommentScheduler] 실행 실패: botAvatarId={}, type={}",
          botAvatarId, schedule.getType(), e);
    }
  }

  private void saveSchedules(Long botAvatarId, LocalDate today, BotScheduleType type, int count) {
    List<LocalDateTime> times = generateRandomTimes(today, count);

    for (LocalDateTime time : times) {
      BotSchedule schedule = BotSchedule.builder()
          .botAvatarId(botAvatarId)
          .scheduledDate(today)
          .scheduledTime(time)
          .type(type)
          .build();
      botScheduleRepository.save(schedule);
    }

    log.info("[BotCommentScheduler] botAvatarId={}, type={}, 예약 시각: {}", botAvatarId, type, times);
  }

  private int randomCount(int min, int max) {
    if (max <= min) return min;
    return min + random.nextInt(max - min + 1);
  }

  private List<LocalDateTime> generateRandomTimes(LocalDate today, int count) {
    List<LocalDateTime> times = new ArrayList<>();
    int attempts = 0;
    LocalDateTime now = LocalDateTime.now();

    while (times.size() < count && attempts < 200) {
      attempts++;
      int hour = random.nextInt(24);
      int minute = random.nextInt(60);
      LocalDateTime candidate = LocalDateTime.of(today, LocalTime.of(hour, minute));

      if (candidate.isBefore(now)) {  // 이미 지난 시각은 후보에서 제외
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