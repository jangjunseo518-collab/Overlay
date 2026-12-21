package com.overlay.overlay.game.core.weather;

import java.util.List;
import java.util.Map;

/**
 * 한 날씨 프로필의 규칙.
 *
 * @param seasonRemap 이 프로필에서 계절을 다르게 보이게 하는 규칙. 예: 겨울이 없는 숲은 WINTER → SUMMER
 * @param outcomes    (보이는) 계절별로 날씨가 나올 가중치
 */
public record WeatherRules(Map<Season, Season> seasonRemap,
                           Map<Season, List<Outcome>> outcomes) {

  public record Outcome(WeatherType type, int weight) {

  }

  public Season shown(Season actual) {
    return seasonRemap.getOrDefault(actual, actual);
  }
}