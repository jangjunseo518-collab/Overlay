package com.overlay.overlay.avatar.entity;

// 점수로 나눈 호감도 단계
public enum AffinityLevel {
  STRANGER,       // 낯선 사이
  ACQUAINTANCE,   // 아는 사이
  CLOSE;          // 친한 사이

  public static final int ACQUAINTANCE_SCORE = 30;
  public static final int CLOSE_SCORE = 100;

  public static AffinityLevel of(int score) {
    if (score >= CLOSE_SCORE) {
      return CLOSE;
    }
    if (score >= ACQUAINTANCE_SCORE) {
      return ACQUAINTANCE;
    }
    return STRANGER;
  }

  // 다음 단계까지 진행률(0.0~1.0). 친한 사이는 항상 1.0
  public static double progress(int score) {
    if (score >= CLOSE_SCORE) {
      return 1.0;
    }
    if (score >= ACQUAINTANCE_SCORE) {
      return (double) (score - ACQUAINTANCE_SCORE) / (CLOSE_SCORE - ACQUAINTANCE_SCORE);
    }
    return (double) Math.max(score, 0) / ACQUAINTANCE_SCORE;
  }
}