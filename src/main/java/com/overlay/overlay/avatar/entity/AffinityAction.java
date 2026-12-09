package com.overlay.overlay.avatar.entity;

// 호감도를 올리는 행동과 점수
public enum AffinityAction {
  DM(2),
  LIKE(1),
  COMMENT(1),
  REPLY(1);

  private final int points;

  AffinityAction(int points) {
    this.points = points;
  }

  public int points() {
    return points;
  }
}