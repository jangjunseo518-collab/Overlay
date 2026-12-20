package com.overlay.overlay.game.core.random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WeightedPickerTest {

  @Test
  void 가중치_비율대로_뽑힌다() {
    Random random = SeededRandom.of("picker-test");
    List<Integer> items = List.of(1, 3); // 가중치 1 : 3
    int firstCount = 0;

    for (int i = 0; i < 10_000; i++) {
      if (WeightedPicker.pick(items, Integer::doubleValue, random) == 1) {
        firstCount++;
      }
    }

    assertThat(firstCount / 10_000.0).isBetween(0.22, 0.28);
  }

  @Test
  void 가중치가_0인_항목은_절대_뽑히지_않는다() {
    Random random = SeededRandom.of("picker-zero");
    List<String> items = List.of("A", "B", "C");

    for (int i = 0; i < 5_000; i++) {
      assertThat(WeightedPicker.pick(items, s -> s.equals("B") ? 0 : 1, random))
          .isNotEqualTo("B");
    }
  }

  @Test
  void 항목이_하나면_그것을_고른다() {
    assertThat(WeightedPicker.pick(List.of("only"), s -> 5, new Random(1))).isEqualTo("only");
  }

  @Test
  void 같은_시드면_같은_결과다() {
    List<String> items = List.of("a", "b", "c", "d");

    String first = WeightedPicker.pick(items, s -> 1, SeededRandom.of("same"));
    String second = WeightedPicker.pick(items, s -> 1, SeededRandom.of("same"));

    assertThat(first).isEqualTo(second);
  }

  @Test
  void 잘못된_입력은_거부한다() {
    Random random = new Random(1);

    assertThatThrownBy(() -> WeightedPicker.pick(List.<String>of(), s -> 1, random))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> WeightedPicker.pick(List.of("a"), s -> -1, random))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> WeightedPicker.pick(List.of("a", "b"), s -> 0, random))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> WeightedPicker.pick(List.of("a"), s -> Double.NaN, random))
        .isInstanceOf(IllegalArgumentException.class);
  }
}