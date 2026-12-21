package com.overlay.overlay.game.core.ap;

/**
 * AP 지급 규칙.
 *
 * @param dailyGrant 하루(새벽 5시 기준)에 한 번 받는 양
 * @param cap        지급으로 채워지는 보유 상한. 퀘스트 보상 같은 직접 지급은 이 상한을 넘을 수 있다
 */
public record ApPolicy(int dailyGrant, int cap) {

  public ApPolicy {
    if (dailyGrant < 0) {
      throw new IllegalArgumentException("하루 지급량은 0 이상이어야 합니다: " + dailyGrant);
    }
    if (cap < 1) {
      throw new IllegalArgumentException("보유 상한은 1 이상이어야 합니다: " + cap);
    }
  }
}