package com.overlay.overlay.dm.bot;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

// 일일 한도가 초기화되는 시각(태평양 시간 자정)을 계산하고 "오후 5시"처럼 표현한다
public final class DmBotResetTime {

  private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Seoul");

  private DmBotResetTime() {
  }

  // now 이후 처음 오는 태평양 시간 자정
  public static ZonedDateTime nextReset(Instant now) {
    return now.atZone(DmBotQuotaService.PACIFIC)
        .toLocalDate().plusDays(1)
        .atStartOfDay(DmBotQuotaService.PACIFIC);
  }

  // DB에 저장하는 시각은 서버 기본 시간대의 LocalDateTime이다
  public static LocalDateTime toServerLocal(ZonedDateTime time) {
    return time.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
  }

  // 한국 시간 기준 "오후 5시", "오전 12시", "오후 5시 30분"
  public static String displayText(ZonedDateTime time) {
    ZonedDateTime seoul = time.withZoneSameInstant(DISPLAY_ZONE);
    int hour = seoul.getHour();
    int minute = seoul.getMinute();
    String period = hour < 12 ? "오전" : "오후";
    int hour12 = hour % 12 == 0 ? 12 : hour % 12;
    return minute == 0
        ? period + " " + hour12 + "시"
        : period + " " + hour12 + "시 " + minute + "분";
  }
}