package com.overlay.overlay.game.core.weather;

import com.overlay.overlay.game.core.random.SeededRandom;
import com.overlay.overlay.game.core.random.WeightedPicker;
import com.overlay.overlay.game.core.time.GameTime;
import java.util.Comparator;
import java.util.List;

/**
 * 날씨 프로필의 규칙과 게임 시각으로 그 장소의 계절과 날씨를 계산한다.
 * 아무것도 저장하지 않고 같은 입력이면 항상 같은 결과라서 모든 유저가 같은 날씨를 본다.
 * 날씨는 시간대(50분)마다 새로 정해진다.
 *
 * 주의: 시드 구성(weather, 프로필 code, 시간대 번호)을 바꾸면 모든 날씨가 한꺼번에 달라진다.
 * 골든 값 테스트가 깨지면 바꾸지 말 것.
 */
public final class WeatherCalculator {

  private WeatherCalculator() {
  }

  public static Weather at(String profileCode, WeatherRules rules, GameTime time) {
    Season shown = rules.shown(Season.at(time.dayIndex()));
    List<WeatherRules.Outcome> outcomes = rules.outcomes().get(shown);
    if (outcomes == null || outcomes.isEmpty()) {
      throw new IllegalStateException(
          "날씨 프로필 " + profileCode + " 에 " + shown + " 계절의 규칙이 없음");
    }
    // 나열 순서가 결과에 영향을 주지 않도록 날씨 종류 순서로 정렬한다
    List<WeatherRules.Outcome> sorted = outcomes.stream()
        .sorted(Comparator.comparingInt(o -> o.type().ordinal()))
        .toList();
    WeatherRules.Outcome picked = WeightedPicker.pick(sorted, o -> o.weight(),
        SeededRandom.of("weather", profileCode, time.slotIndex()));
    return new Weather(shown, picked.type());
  }
}