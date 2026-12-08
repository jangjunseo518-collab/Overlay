package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class DmBotResetTimeTest {

  private static final ZoneId PACIFIC = ZoneId.of("America/Los_Angeles");

  @Test
  void 다음_초기화는_태평양_시간_자정이다() {
    Instant now = ZonedDateTime.of(2026, 12, 8, 10, 30, 0, 0, PACIFIC).toInstant();

    assertThat(DmBotResetTime.nextReset(now))
        .isEqualTo(ZonedDateTime.of(2026, 12, 9, 0, 0, 0, 0, PACIFIC));
  }

  @Test
  void 자정_직전이어도_다음날_자정이다() {
    Instant now = ZonedDateTime.of(2026, 12, 8, 23, 59, 59, 0, PACIFIC).toInstant();

    assertThat(DmBotResetTime.nextReset(now))
        .isEqualTo(ZonedDateTime.of(2026, 12, 9, 0, 0, 0, 0, PACIFIC));
  }

  @Test
  void 겨울에는_한국_시간_오후_5시다() {
    ZonedDateTime reset = ZonedDateTime.of(2026, 12, 9, 0, 0, 0, 0, PACIFIC);

    assertThat(DmBotResetTime.displayText(reset)).isEqualTo("오후 5시");
  }

  @Test
  void 여름에는_한국_시간_오후_4시다() {
    ZonedDateTime reset = ZonedDateTime.of(2026, 7, 9, 0, 0, 0, 0, PACIFIC);

    assertThat(DmBotResetTime.displayText(reset)).isEqualTo("오후 4시");
  }

  @Test
  void 오전_오후와_12시를_올바르게_표현한다() {
    ZoneId seoul = ZoneId.of("Asia/Seoul");

    assertThat(DmBotResetTime.displayText(ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, seoul)))
        .isEqualTo("오전 12시");
    assertThat(DmBotResetTime.displayText(ZonedDateTime.of(2026, 1, 1, 9, 0, 0, 0, seoul)))
        .isEqualTo("오전 9시");
    assertThat(DmBotResetTime.displayText(ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, seoul)))
        .isEqualTo("오후 12시");
    assertThat(DmBotResetTime.displayText(ZonedDateTime.of(2026, 1, 1, 17, 30, 0, 0, seoul)))
        .isEqualTo("오후 5시 30분");
  }

  @Test
  void 서버_시간대의_로컬_시각으로_바꿔도_같은_순간이다() {
    ZonedDateTime reset = ZonedDateTime.of(2026, 12, 9, 0, 0, 0, 0, PACIFIC);

    assertThat(DmBotResetTime.toServerLocal(reset).atZone(ZoneId.systemDefault()).toInstant())
        .isEqualTo(reset.toInstant());
  }



}