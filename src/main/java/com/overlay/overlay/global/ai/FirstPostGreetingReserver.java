package com.overlay.overlay.global.ai;

import java.time.LocalDateTime;
import java.util.Random;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FirstPostGreetingReserver {

  private static final int MIN_DELAY_SECONDS = 20;
  private static final int MAX_DELAY_SECONDS = 180;

  private final GreetingBotSelector greetingBotSelector;
  private final BotScheduleRepository botScheduleRepository;
  private final Random random = new Random();

  // 호출한 쪽의 트랜잭션에 참여한다(글 저장과 함께 커밋/롤백)
  public void reserve() {
    Long botAvatarId = greetingBotSelector.pickAndMark();
    int delay = MIN_DELAY_SECONDS + random.nextInt(MAX_DELAY_SECONDS - MIN_DELAY_SECONDS + 1);
    LocalDateTime scheduledTime = LocalDateTime.now().plusSeconds(delay);

    BotSchedule schedule = BotSchedule.builder()
        .botAvatarId(botAvatarId)
        .scheduledDate(scheduledTime.toLocalDate())
        .scheduledTime(scheduledTime)
        .type(BotScheduleType.FIRST_POST_GREETING)
        .build();
    botScheduleRepository.save(schedule);

    log.info("[FirstPostGreeting] 인사 예약: botAvatarId={}, 예약 시각={}", botAvatarId, scheduledTime);
  }
}