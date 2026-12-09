package com.overlay.overlay.avatar.entity;

// 점수로 나눈 호감도 단계
public enum AffinityLevel {
  STRANGER,       // 낯선 사이
  ACQUAINTANCE,   // 아는 사이
  CLOSE;          // 친한 사이

  public static final int ACQUAINTANCE_SCORE = 30;
  public static final int CLOSE_SCORE = 60;
  // 게이지와 확률이 끝나는 점수. 점수는 이보다 커질 수 있지만 게이지와 확률은 여기서 멈춘다
  public static final int MAX_SCORE = 100;

  public static AffinityLevel of(int score) {
    if (score >= CLOSE_SCORE) {
      return CLOSE;
    }
    if (score >= ACQUAINTANCE_SCORE) {
      return ACQUAINTANCE;
    }
    return STRANGER;
  }

  // 현재 단계 구간 안에서의 진행률 (0.0 ~ 1.0). 친한 사이는 60~100 구간
  public static double progress(int score) {
    if (score >= CLOSE_SCORE) {
      return Math.min(1.0, (double) (score - CLOSE_SCORE) / (MAX_SCORE - CLOSE_SCORE));
    }
    if (score >= ACQUAINTANCE_SCORE) {
      return (double) (score - ACQUAINTANCE_SCORE) / (CLOSE_SCORE - ACQUAINTANCE_SCORE);
    }
    return (double) Math.max(score, 0) / ACQUAINTANCE_SCORE;
  }
}