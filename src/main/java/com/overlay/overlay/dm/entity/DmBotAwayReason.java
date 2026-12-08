package com.overlay.overlay.dm.entity;

// 봇이 자리를 비운 이유
public enum DmBotAwayReason {
  COOLDOWN,   // 10분 구간의 답장 한도를 다 썼다
  ERROR,      // 답장 생성이 연속으로 실패했다
  LIMIT       // 사용자·키 일일 한도를 다 썼다
}