package com.overlay.overlay.avatar.entity;

// 호감도를 올리는 행동과 점수
public enum AffinityAction {
  DM(2, true),
  LIKE(1, true),
  COMMENT(1, true),
  REPLY(1, true),
  NOTE(5, false),     // 소개글 첫 작성. 캐릭터당 한 번, 하루 한도와 별개
  FOLLOW(5, false);   // 봇 팔로우. 캐릭터당 한 번, 하루 한도와 별개

  private final int points;
  private final boolean countsTowardDailyCap;

  AffinityAction(int points, boolean countsTowardDailyCap) {
    this.points = points;
    this.countsTowardDailyCap = countsTowardDailyCap;
  }

  public int points() {
    return points;
  }

  public boolean countsTowardDailyCap() {
    return countsTowardDailyCap;
  }
}