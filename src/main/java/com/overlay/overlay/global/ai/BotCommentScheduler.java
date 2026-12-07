package com.overlay.overlay.global.ai;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotCommentScheduler {

  private static final Map<Long, Long> WORLD_ID_BY_AVATAR_ID = Map.of(
      1000L, 1L, 1001L, 1L, 1002L, 1L,
      1003L, 2L, 1004L, 2L, 1005L, 2L,
      1006L, 3L, 1007L, 3L
  );

  private static final List<BotScheduleType> COMMENT_TYPES = List.of(
      BotScheduleType.USER_COMMENT,
      BotScheduleType.BOT_COMMENT,
      BotScheduleType.REPLY_TO_USER,
      BotScheduleType.REPLY_TO_BOT,
      BotScheduleType.BOT_LIKE,
      BotScheduleType.USER_LIKE,
      BotScheduleType.FIRST_POST_GREETING
  );

  private final BotLikeService botLikeService;
  private final BotCommentService botCommentService;
  private final BotScheduleRepository botScheduleRepository;
  private final BotScheduleGenerator botScheduleGenerator;
  private final BotScheduleClaimer claimer;

  @Scheduled(fixedDelay = 60_000)
  public void checkAndExecuteScheduledComments() {
    LocalDate today = LocalDate.now();

    if (!botScheduleRepository.existsByScheduledDateAndType(today, BotScheduleType.USER_COMMENT)) {
      botScheduleGenerator.generateCommentScheduleIfAbsent();
    }

    LocalDateTime now = LocalDateTime.now();

    List<BotSchedule> pendingSchedules = botScheduleRepository
        .findByScheduledDateAndExecutedFalseAndTypeIn(today, COMMENT_TYPES);

    int waitingDone = 0; // 대기 건은 한 번 실행에 1개만 처리

    for (BotSchedule schedule : pendingSchedules) {
      if (schedule.getScheduledTime().isAfter(now)) {
        continue;
      }

      boolean waiting = schedule.isWaiting();
      long minutesLate = Duration.between(schedule.getScheduledTime(), now).toMinutes();

      // 대기 상태가 아닌 건은 기존처럼 5분 넘게 지연되면 스킵
      if (!waiting && minutesLate > 5) {
        if (claimer.claim(schedule.getId(), schedule.getType())) {
          log.info("[BotCommentScheduler] 지연된 예약 스킵: botAvatarId={}, type={}",
              schedule.getBotAvatarId(), schedule.getType());
        }
        continue;
      }

      if (waiting && waitingDone >= 1) {
        continue;
      }

      if (!claimer.claim(schedule.getId(), schedule.getType())) {
        continue;
      }

      boolean done = executeSchedule(schedule);

      if (!done) {
        claimer.markWaiting(schedule.getId());
        log.info("[BotCommentScheduler] 대상 글 없음, 대기 상태로 전환: botAvatarId={}, type={}",
            schedule.getBotAvatarId(), schedule.getType());
      } else if (waiting) {
        waitingDone++;
      }
    }
  }

  // true: 처리 완료(또는 재시도 불필요), false: 대상 글이 없어 대기 필요
  private boolean executeSchedule(BotSchedule schedule) {
    Long botAvatarId = schedule.getBotAvatarId();
    try {
      switch (schedule.getType()) {
        case USER_COMMENT -> {
          return botCommentService.createUserPostComment(botAvatarId);
        }
        case BOT_COMMENT -> {
          Long worldId = WORLD_ID_BY_AVATAR_ID.get(botAvatarId);
          return botCommentService.createBotComment(botAvatarId, worldId);
        }
        case REPLY_TO_USER -> botCommentService.createReplyToUser(botAvatarId);
        case REPLY_TO_BOT -> botCommentService.createReplyToBot(botAvatarId);
        case BOT_LIKE -> botLikeService.tryLikeBotPost(botAvatarId);
        case USER_LIKE -> botLikeService.likeUserPost(botAvatarId);
        case FIRST_POST_GREETING -> botCommentService.greetFirstPost(botAvatarId);

        default -> log.warn("[BotCommentScheduler] 알 수 없는 타입: {}", schedule.getType());
      }
    } catch (Exception e) {
      log.error("[BotCommentScheduler] 실행 실패: botAvatarId={}, type={}",
          botAvatarId, schedule.getType(), e);
    }
    return true;
  }
}