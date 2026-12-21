package com.overlay.overlay.game.core.weather;

/**
 * 게임 계절. 한 계절은 게임 36일(현실 7.5일)이고, 네 계절이 한 바퀴 돌면 한 해(현실 30일)다.
 * 기준 시각(epoch)의 첫날이 봄의 첫날이다.
 */
public enum Season {
  SPRING("봄"),
  SUMMER("여름"),
  AUTUMN("가을"),
  WINTER("겨울");

  public static final int DAYS_PER_SEASON = 36;

  private static final Season[] ALL = values();

  private final String label;

  Season(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }

  // dayIndex 는 GameTime.dayIndex(). epoch 이전(음수)이어도 계절이 이어서 계산된다
  public static Season at(long dayIndex) {
    long seasonNumber = Math.floorDiv(dayIndex, (long) DAYS_PER_SEASON);
    return ALL[(int) Math.floorMod(seasonNumber, (long) ALL.length)];
  }
}