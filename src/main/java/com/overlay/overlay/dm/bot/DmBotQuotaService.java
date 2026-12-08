package com.overlay.overlay.dm.bot;

import java.time.LocalDate;
import java.time.ZoneId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Gemini를 호출하기 전에 분당·일일 한도를 확인하고 한 번 쓴 것으로 센다
@Slf4j
@Service
public class DmBotQuotaService {

  public enum Result {
    OK,
    MINUTE_LIMIT,   // 키 그룹의 분당 한도: 잠시 뒤에 다시 시도
    USER_LIMIT,     // 사용자(계정)의 일일 한도: 템플릿으로 대체
    KEY_LIMIT       // 키 그룹의 일일 한도: 템플릿으로 대체
  }

  // Google의 일일 한도(RPD) 초기화 기준
  static final ZoneId PACIFIC = ZoneId.of("America/Los_Angeles");

  private final DmBotUsageStore usageStore;
  private final DmBotMinuteLimiter minuteLimiter;
  private final int keyDailyLimit;
  private final int userDailyLimit;

  public DmBotQuotaService(
      DmBotUsageStore usageStore,
      @Value("${dm.bot.key-daily-limit:150}") int keyDailyLimit,
      @Value("${dm.bot.key-minute-limit:8}") int keyMinuteLimit,
      @Value("${dm.bot.user-daily-limit:30}") int userDailyLimit) {
    this.usageStore = usageStore;
    this.minuteLimiter = new DmBotMinuteLimiter(keyMinuteLimit);
    this.keyDailyLimit = keyDailyLimit;
    this.userDailyLimit = userDailyLimit;
  }

  // OK이면 이번 호출이 이미 센 것으로 기록된 상태다 (재시도도 호출로 센다)
  @Transactional
  public Result tryAcquire(Long botAvatarId, Long userId) {
    String group = DmBotKeyGroup.of(botAvatarId);

    if (!minuteLimiter.tryAcquire(group, System.currentTimeMillis())) {
      return Result.MINUTE_LIMIT;
    }

    LocalDate today = LocalDate.now(PACIFIC);
    String userScope = "user:" + userId;

    if (!usageStore.tryIncrement(userScope, today, userDailyLimit)) {
      log.info("[DM봇] 사용자 일일 한도 도달: userId={}", userId);
      return Result.USER_LIMIT;
    }
    if (!usageStore.tryIncrement("key:" + group, today, keyDailyLimit)) {
      usageStore.decrement(userScope, today);   // 실제로 호출하지 않으니 사용자 몫은 되돌린다
      log.warn("[DM봇] 키 일일 한도 도달: group={}", group);
      return Result.KEY_LIMIT;
    }
    return Result.OK;
  }

  public int usedToday(String scope) {
    return usageStore.count(scope, LocalDate.now(PACIFIC));
  }
}