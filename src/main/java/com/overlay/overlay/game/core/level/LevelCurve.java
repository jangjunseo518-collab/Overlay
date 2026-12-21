package com.overlay.overlay.game.core.level;

/**
 * 레벨이 오르는 데 필요한 경험치 곡선. 아무것도 저장하지 않는 계산기다.
 * 레벨 L 에서 L+1 로 가는 데 필요한 경험치 = base + linear*(L-1) + quad*(L-1)^2
 * 숫자는 application.yaml 의 game.level.* 설정값이라 코드 수정 없이 조정할 수 있다.
 * 경험치는 처음부터 쌓인 "누적 경험치"로 다룬다.
 */
public final class LevelCurve {

  private final int maxLevel;
  private final long base;
  private final long linear;
  private final long quad;

  public LevelCurve(int maxLevel, long base, long linear, long quad) {
    if (maxLevel < 1) {
      throw new IllegalArgumentException("최대 레벨은 1 이상이어야 합니다: " + maxLevel);
    }
    if (base < 1 || linear < 0 || quad < 0) {
      throw new IllegalArgumentException("경험치 곡선 값이 잘못됨: " + base + ", " + linear + ", " + quad);
    }
    this.maxLevel = maxLevel;
    this.base = base;
    this.linear = linear;
    this.quad = quad;
  }

  public int maxLevel() {
    return maxLevel;
  }

  /** 이 레벨에서 다음 레벨로 가는 데 필요한 경험치. 최대 레벨이면 0 */
  public long expToNext(int level) {
    checkLevel(level);
    if (level >= maxLevel) {
      return 0;
    }
    long step = level - 1L;
    return base + linear * step + quad * step * step;
  }

  /** 이 레벨에 도달하기 위해 처음부터 쌓아야 하는 누적 경험치 */
  public long totalExpFor(int level) {
    checkLevel(level);
    long total = 0;
    for (int l = 1; l < level; l++) {
      total += expToNext(l);
    }
    return total;
  }

  /** 누적 경험치로 현재 레벨을 구한다. 최대 레벨을 넘지 않는다 */
  public int levelFor(long totalExp) {
    if (totalExp < 0) {
      throw new IllegalArgumentException("경험치는 0 이상이어야 합니다: " + totalExp);
    }
    int level = 1;
    long remaining = totalExp;
    while (level < maxLevel && remaining >= expToNext(level)) {
      remaining -= expToNext(level);
      level++;
    }
    return level;
  }

  /** 쌓을 수 있는 경험치의 최댓값 (최대 레벨에 도달하는 데 필요한 양) */
  public long maxTotalExp() {
    return totalExpFor(maxLevel);
  }

  private void checkLevel(int level) {
    if (level < 1 || level > maxLevel) {
      throw new IllegalArgumentException("레벨은 1~" + maxLevel + " 이어야 합니다: " + level);
    }
  }
}