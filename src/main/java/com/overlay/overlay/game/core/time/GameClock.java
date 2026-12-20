package com.overlay.overlay.game.core.time;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * 현실 시각을 게임 시간으로 바꾸는 계산기. 아무것도 저장하지 않는다.
 * 같은 시각을 넣으면 항상 같은 결과가 나오므로 모든 유저가 같은 시간대를 본다.
 *
 * 게임 하루는 현실 gameDayRealMinutes 분이고, 6칸의 시간대로 나뉜다.
 * 24시간이 하루 길이로 나누어떨어지면 매일 같은 현실 시각에 같은 시간대가 나오므로
 * 하루 길이는 24시간의 약수가 아닌 값(예: 300분)을 쓴다.
 */
public class GameClock {

  private final Clock clock;
  private final Instant epoch;
  private final long slotSeconds;

  public GameClock(Clock clock, Instant epoch, int gameDayRealMinutes) {
    if (gameDayRealMinutes <= 0 || gameDayRealMinutes % TimeSlot.PER_DAY != 0) {
      throw new IllegalArgumentException(
          "게임 하루 길이(분)는 " + TimeSlot.PER_DAY + "의 배수인 양수여야 합니다: " + gameDayRealMinutes);
    }
    this.clock = clock;
    this.epoch = epoch;
    this.slotSeconds = gameDayRealMinutes * 60L / TimeSlot.PER_DAY;
  }

  public GameTime now() {
    return at(clock.instant());
  }

  public GameTime at(Instant instant) {
    long elapsedSeconds = Duration.between(epoch, instant).getSeconds();
    long slotIndex = Math.floorDiv(elapsedSeconds, slotSeconds);
    long dayIndex = Math.floorDiv(slotIndex, TimeSlot.PER_DAY);
    int slotInDay = (int) Math.floorMod(slotIndex, (long) TimeSlot.PER_DAY);
    return new GameTime(dayIndex, TimeSlot.ofIndex(slotInDay), slotIndex);
  }
}