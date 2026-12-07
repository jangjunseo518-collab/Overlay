package com.overlay.overlay.global.ai;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * 첫 글 인사를 할 봇을 고른다.
 * - 최근 5분 안에 인사한 봇은 제외하고 나머지 중 무작위로 선택
 * - 모든 봇이 제외 상태면, 가장 오래전에 인사한 봇을 선택
 * 상태는 서버 메모리에만 저장한다(재시작하면 초기화).
 */
@Component
public class GreetingBotSelector {

  private static final List<Long> BOT_AVATAR_IDS =
      List.of(1000L, 1001L, 1002L, 1003L, 1004L, 1005L, 1006L, 1007L);
  private static final Duration COOLDOWN = Duration.ofMinutes(5);

  private final Map<Long, LocalDateTime> lastGreetedAt = new HashMap<>();
  private final Random random = new Random();

  public synchronized Long pickAndMark() {
    LocalDateTime now = LocalDateTime.now();

    List<Long> available = BOT_AVATAR_IDS.stream()
        .filter(id -> {
          LocalDateTime last = lastGreetedAt.get(id);
          return last == null || last.plus(COOLDOWN).isBefore(now);
        })
        .toList();

    Long picked;
    if (!available.isEmpty()) {
      picked = available.get(random.nextInt(available.size()));
    } else {
      // 모두 제외 상태: 가장 먼저 제외된(가장 오래전에 인사한) 봇
      picked = BOT_AVATAR_IDS.stream()
          .min(Comparator.comparing(lastGreetedAt::get))
          .orElseThrow();
    }

    lastGreetedAt.put(picked, now);
    return picked;
  }
}
