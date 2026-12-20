package com.overlay.overlay.game.core.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 일일 퀘스트와 행동력이 갱신되는 "현실 시간" 기준 하루. 게임 시계와는 별개다.
 * 한국 시간 기준으로 resetHour 시에 하루가 바뀐다. (예: 5 → 새벽 5시)
 * 한국은 서머타임이 없어서 단순한 시간 차감으로 계산해도 안전하다.
 */
public class DailyResetPolicy {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private final int resetHour;

  public DailyResetPolicy(int resetHour) {
    if (resetHour < 0 || resetHour > 23) {
      throw new IllegalArgumentException("갱신 시각(시)은 0~23이어야 합니다: " + resetHour);
    }
    this.resetHour = resetHour;
  }

  /** 이 시각이 속한 "게임 날짜 키". 새벽 5시 전이면 전날로 센다. */
  public LocalDate dayKey(Instant instant) {
    return instant.atZone(KST).minusHours(resetHour).toLocalDate();
  }

  /** 이 시각 이후 처음 오는 갱신 시각 */
  public Instant nextReset(Instant instant) {
    return dayKey(instant).plusDays(1).atTime(resetHour, 0).atZone(KST).toInstant();
  }
}