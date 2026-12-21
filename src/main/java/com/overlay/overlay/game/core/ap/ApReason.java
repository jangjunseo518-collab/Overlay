package com.overlay.overlay.game.core.ap;

// AP 가 늘거나 줄어든 이유. 내역(원장)에 그대로 남는다
public enum ApReason {
  INITIAL,        // 처음 지갑을 만들 때 받는 첫날 지급분
  DAILY_GRANT,    // 하루 지급
  QUEST_REWARD,   // 퀘스트 보상
  PURCHASE,       // 인게임 돈으로 구매
  CONTENT_ENTRY   // 던전, 미궁, 숲 공략 비용
}