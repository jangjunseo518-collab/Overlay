package com.overlay.overlay.game.core.random;

import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.random.RandomGenerator;

/**
 * 가중치 랜덤 선택. NPC 위치, 날씨, 퀘스트 발급, 드랍 등이 함께 쓴다.
 * 가중치가 0인 항목은 절대 뽑히지 않는다.
 */
public final class WeightedPicker {

  private WeightedPicker() {
  }

  public static <T> T pick(List<T> items, ToDoubleFunction<? super T> weightOf,
      RandomGenerator random) {
    if (items == null || items.isEmpty()) {
      throw new IllegalArgumentException("선택할 항목이 없습니다.");
    }
    double[] weights = new double[items.size()];
    double total = 0;
    for (int i = 0; i < weights.length; i++) {
      double weight = weightOf.applyAsDouble(items.get(i));
      if (Double.isNaN(weight) || Double.isInfinite(weight) || weight < 0) {
        throw new IllegalArgumentException("가중치는 0 이상의 유한한 수여야 합니다: " + weight);
      }
      weights[i] = weight;
      total += weight;
    }
    if (total <= 0) {
      throw new IllegalArgumentException("가중치의 합이 0입니다.");
    }

    double target = random.nextDouble() * total;
    double cumulative = 0;
    T lastPositive = null;
    for (int i = 0; i < weights.length; i++) {
      if (weights[i] <= 0) {
        continue;
      }
      cumulative += weights[i];
      lastPositive = items.get(i);
      if (target < cumulative) {
        return lastPositive;
      }
    }
    return lastPositive; // 부동소수점 오차로 끝까지 못 찾은 경우
  }
}