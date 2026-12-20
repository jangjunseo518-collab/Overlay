package com.overlay.overlay.game.core.time;

/**
 * 게임 하루를 6등분한 시간대. 선언 순서가 하루 안의 진행 순서다.
 */
public enum TimeSlot {
  DAWN("새벽"),
  MORNING("아침"),
  NOON("낮"),
  AFTERNOON("오후"),
  EVENING("저녁"),
  NIGHT("밤");

  private static final TimeSlot[] ALL = values();

  /** 하루를 나눈 칸 수 */
  public static final int PER_DAY = ALL.length;

  private final String label;

  TimeSlot(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }

  public static TimeSlot ofIndex(int index) {
    return ALL[index];
  }
}