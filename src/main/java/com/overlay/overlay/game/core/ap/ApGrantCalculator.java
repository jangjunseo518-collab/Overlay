package com.overlay.overlay.game.core.ap;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 마지막으로 지급받은 날부터 오늘까지 밀린 하루 지급분을 계산한다.
 * 예약 작업 없이 지갑을 열 때 한 번에 계산하므로 서버가 잠들어 있어도 안전하다.
 * 지급으로는 보유 상한까지만 채워지고, 이미 상한 이상이면 지급분은 사라진다 (깎지는 않는다).
 */
public final class ApGrantCalculator {

  private ApGrantCalculator() {
  }

  public record Result(int balance, int granted) {

  }

  public static Result grant(int balance, LocalDate lastGrantDay, LocalDate today,
      ApPolicy policy) {
    long days = ChronoUnit.DAYS.between(lastGrantDay, today);
    if (days <= 0) {
      return new Result(balance, 0);
    }
    long room = Math.max(0L, (long) policy.cap() - balance);
    long granted = Math.min(days * policy.dailyGrant(), room);
    return new Result(balance + (int) granted, (int) granted);
  }
}