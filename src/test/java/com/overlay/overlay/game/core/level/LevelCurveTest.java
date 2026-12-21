package com.overlay.overlay.game.core.level;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class LevelCurveTest {

  private final LevelCurve curve = new LevelCurve(100, 100, 50, 5);

  @Test
  void 레벨별_필요_경험치는_공식대로다() {
    assertThat(curve.expToNext(1)).isEqualTo(100);
    assertThat(curve.expToNext(2)).isEqualTo(155);
    assertThat(curve.expToNext(10)).isEqualTo(955);
    assertThat(curve.expToNext(99)).isEqualTo(53020);
  }

  @Test
  void 최대_레벨은_더_오를_곳이_없다() {
    assertThat(curve.expToNext(100)).isZero();
  }

  @Test
  void 누적_경험치로_레벨을_구한다() {
    assertThat(curve.levelFor(0)).isEqualTo(1);
    assertThat(curve.levelFor(99)).isEqualTo(1);
    assertThat(curve.levelFor(100)).isEqualTo(2);
    assertThat(curve.levelFor(254)).isEqualTo(2);
    assertThat(curve.levelFor(255)).isEqualTo(3);
  }

  @Test
  void 모든_레벨에서_경계값이_정확하다() {
    for (int level = 2; level <= 100; level++) {
      assertThat(curve.levelFor(curve.totalExpFor(level))).isEqualTo(level);
      assertThat(curve.levelFor(curve.totalExpFor(level) - 1)).isEqualTo(level - 1);
    }
  }

  @Test
  void 경험치가_아무리_많아도_최대_레벨을_넘지_않는다() {
    assertThat(curve.levelFor(Long.MAX_VALUE / 2)).isEqualTo(100);
    assertThat(curve.maxTotalExp()).isEqualTo(curve.totalExpFor(100));
  }

  @Test
  void 잘못된_값은_예외() {
    assertThatThrownBy(() -> new LevelCurve(0, 100, 50, 5))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> curve.expToNext(101))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> curve.levelFor(-1))
        .isInstanceOf(IllegalArgumentException.class);
  }
}