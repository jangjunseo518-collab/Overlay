package com.overlay.overlay.game.core.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class DailyResetPolicyTest {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private final DailyResetPolicy policy = new DailyResetPolicy(5);

  private static Instant kst(int month, int day, int hour, int minute, int second) {
    return ZonedDateTime.of(2026, month, day, hour, minute, second, 0, KST).toInstant();
  }

  @Test
  void 새벽_5시_전이면_전날로_센다() {
    assertThat(policy.dayKey(kst(12, 21, 4, 59, 59))).isEqualTo(LocalDate.of(2026, 12, 20));
  }

  @Test
  void 새벽_5시부터_새로운_하루다() {
    assertThat(policy.dayKey(kst(12, 21, 5, 0, 0))).isEqualTo(LocalDate.of(2026, 12, 21));
  }

  @Test
  void UTC로_들어와도_한국_시간으로_계산한다() {
    // UTC 20:00 = KST 다음 날 05:00
    assertThat(policy.dayKey(Instant.parse("2026-12-20T20:00:00Z")))
        .isEqualTo(LocalDate.of(2026, 12, 21));
  }

  @Test
  void 다음_갱신은_가장_가까운_새벽_5시다() {
    assertThat(policy.nextReset(kst(12, 21, 4, 0, 0))).isEqualTo(kst(12, 21, 5, 0, 0));
    assertThat(policy.nextReset(kst(12, 21, 5, 0, 0))).isEqualTo(kst(12, 22, 5, 0, 0));
    assertThat(policy.nextReset(kst(12, 21, 23, 0, 0))).isEqualTo(kst(12, 22, 5, 0, 0));
  }

  @Test
  void 갱신_시각을_0시로_두면_자정_기준이다() {
    assertThat(new DailyResetPolicy(0).dayKey(kst(12, 21, 4, 59, 59)))
        .isEqualTo(LocalDate.of(2026, 12, 21));
  }

  @Test
  void 갱신_시각이_범위를_벗어나면_거부한다() {
    assertThatThrownBy(() -> new DailyResetPolicy(24)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new DailyResetPolicy(-1)).isInstanceOf(IllegalArgumentException.class);
  }
}