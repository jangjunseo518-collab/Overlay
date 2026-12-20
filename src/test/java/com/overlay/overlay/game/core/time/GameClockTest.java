package com.overlay.overlay.game.core.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GameClockTest {

  private static final Instant EPOCH = OffsetDateTime.parse("2027-01-01T05:00:00+09:00")
      .toInstant();
  private static final int DAY_MINUTES = 300; // 시간대 한 칸 = 50분

  private final GameClock clock = new GameClock(Clock.fixed(EPOCH, ZoneOffset.UTC), EPOCH,
      DAY_MINUTES);

  @Test
  void 기준_시각은_0일_새벽이다() {
    GameTime time = clock.at(EPOCH);

    assertThat(time.dayIndex()).isZero();
    assertThat(time.slot()).isEqualTo(TimeSlot.DAWN);
    assertThat(time.slotIndex()).isZero();
  }

  @Test
  void 시간대는_50분마다_바뀐다() {
    assertThat(clock.at(EPOCH.plusSeconds(49 * 60 + 59)).slot()).isEqualTo(TimeSlot.DAWN);
    assertThat(clock.at(EPOCH.plus(Duration.ofMinutes(50))).slot()).isEqualTo(TimeSlot.MORNING);
    assertThat(clock.at(EPOCH.plusSeconds(249 * 60 + 59)).slot()).isEqualTo(TimeSlot.EVENING);
    assertThat(clock.at(EPOCH.plus(Duration.ofMinutes(250))).slot()).isEqualTo(TimeSlot.NIGHT);
  }

  @Test
  void 하루_길이가_지나면_다음_게임_하루가_시작된다() {
    GameTime time = clock.at(EPOCH.plus(Duration.ofMinutes(DAY_MINUTES)));

    assertThat(time.dayIndex()).isEqualTo(1);
    assertThat(time.slot()).isEqualTo(TimeSlot.DAWN);
    assertThat(time.slotIndex()).isEqualTo(6);
  }

  @Test
  void 기준_시각_이전도_계산된다() {
    GameTime justBefore = clock.at(EPOCH.minusSeconds(1));

    assertThat(justBefore.dayIndex()).isEqualTo(-1);
    assertThat(justBefore.slot()).isEqualTo(TimeSlot.NIGHT);
    assertThat(justBefore.slotIndex()).isEqualTo(-1);
    assertThat(clock.at(EPOCH.minus(Duration.ofMinutes(50))).slotIndex()).isEqualTo(-1);
    assertThat(clock.at(EPOCH.minusSeconds(50 * 60 + 1)).slotIndex()).isEqualTo(-2);
  }

  @Test
  void 초_미만의_시각도_바닥_나눗셈으로_처리한다() {
    assertThat(clock.at(EPOCH.plusMillis(500)).slotIndex()).isZero();
    assertThat(clock.at(EPOCH.minusMillis(500)).slotIndex()).isEqualTo(-1);
  }

  @Test
  void now는_주입한_시계를_따른다() {
    Clock fixed = Clock.fixed(EPOCH.plus(Duration.ofMinutes(60)), ZoneOffset.UTC);

    GameTime time = new GameClock(fixed, EPOCH, DAY_MINUTES).now();

    assertThat(time.slot()).isEqualTo(TimeSlot.MORNING);
  }

  @Test
  void 같은_현실_시각에_접속해도_5일_동안_5가지_시간대를_만난다() {
    Instant tenPm = OffsetDateTime.parse("2027-01-01T22:00:00+09:00").toInstant();

    Set<TimeSlot> seen = new LinkedHashSet<>();
    for (int day = 0; day < 5; day++) {
      seen.add(clock.at(tenPm.plus(Duration.ofDays(day))).slot());
    }

    assertThat(seen).hasSize(5);
    // 5일(=게임 24일) 뒤에는 처음과 같은 모양으로 돌아온다
    assertThat(clock.at(tenPm.plus(Duration.ofDays(5))).slot())
        .isEqualTo(clock.at(tenPm).slot());
  }

  @Test
  void 하루_길이가_24시간의_약수면_매일_같은_시간대가_나온다_그래서_쓰지_않는다() {
    GameClock fourHours = new GameClock(Clock.systemUTC(), EPOCH, 240);
    Instant tenPm = OffsetDateTime.parse("2027-01-01T22:00:00+09:00").toInstant();

    assertThat(fourHours.at(tenPm.plus(Duration.ofDays(1))).slot())
        .isEqualTo(fourHours.at(tenPm).slot());
  }

  @Test
  void 하루_길이가_6의_배수가_아니면_거부한다() {
    assertThatThrownBy(() -> new GameClock(Clock.systemUTC(), EPOCH, 250))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new GameClock(Clock.systemUTC(), EPOCH, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}