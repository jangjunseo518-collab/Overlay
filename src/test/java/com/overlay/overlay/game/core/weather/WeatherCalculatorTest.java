package com.overlay.overlay.game.core.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.game.core.time.GameTime;
import com.overlay.overlay.game.core.time.TimeSlot;
import com.overlay.overlay.game.core.weather.WeatherRules.Outcome;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WeatherCalculatorTest {

  // 아스텔 도시: 겨울은 맑음 80 / 눈 20, 나머지 계절은 맑음 80 / 비 20
  private static final List<Outcome> CLEAR_RAIN =
      List.of(new Outcome(WeatherType.CLEAR, 80), new Outcome(WeatherType.RAIN, 20));
  private static final List<Outcome> CLEAR_SNOW =
      List.of(new Outcome(WeatherType.CLEAR, 80), new Outcome(WeatherType.SNOW, 20));
  private static final WeatherRules CITY = new WeatherRules(Map.of(), Map.of(
      Season.SPRING, CLEAR_RAIN,
      Season.SUMMER, CLEAR_RAIN,
      Season.AUTUMN, CLEAR_RAIN,
      Season.WINTER, CLEAR_SNOW));

  // 숲: 겨울이 없다. 겨울에는 여름으로 보이고, 맑음 60 / 비 40, 눈 없음
  private static final List<Outcome> FOREST_OUTCOMES =
      List.of(new Outcome(WeatherType.CLEAR, 60), new Outcome(WeatherType.RAIN, 40));
  private static final WeatherRules FOREST = new WeatherRules(
      Map.of(Season.WINTER, Season.SUMMER), Map.of(
      Season.SPRING, FOREST_OUTCOMES,
      Season.SUMMER, FOREST_OUTCOMES,
      Season.AUTUMN, FOREST_OUTCOMES));

  private static final int DAYS = 1440;   // 10년

  private GameTime time(long day, TimeSlot slot) {
    return new GameTime(day, slot, day * TimeSlot.PER_DAY + slot.ordinal());
  }

  private WeatherRules reversedOrder(WeatherRules rules) {
    Map<Season, List<Outcome>> flipped = new EnumMap<>(Season.class);
    rules.outcomes().forEach((season, list) -> {
      List<Outcome> copy = new ArrayList<>(list);
      Collections.reverse(copy);
      flipped.put(season, copy);
    });
    return new WeatherRules(rules.seasonRemap(), flipped);
  }

  @Test
  void 같은_입력은_언제나_같은_날씨_골든값() {
    // 이 값이 바뀌면 모든 날씨가 달라진다. 의도한 변경이 아니면 알고리즘을 되돌릴 것
    assertThat(WeatherCalculator.at("TS_CITY", CITY, time(12, TimeSlot.AFTERNOON)))
        .isEqualTo(new Weather(Season.SPRING, WeatherType.RAIN));
    assertThat(WeatherCalculator.at("TS_CITY", CITY, time(120, TimeSlot.NOON)))
        .isEqualTo(new Weather(Season.WINTER, WeatherType.SNOW));
    assertThat(WeatherCalculator.at("TS_FOREST", FOREST, time(120, TimeSlot.NIGHT)))
        .isEqualTo(new Weather(Season.SUMMER, WeatherType.RAIN));
  }

  @Test
  void 도시는_겨울에만_눈이_오고_다른_계절에는_비가_온다() {
    boolean sawSnow = false;
    boolean sawRain = false;
    for (long day = 0; day < DAYS; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        Weather w = WeatherCalculator.at("TS_CITY", CITY, time(day, slot));
        if (w.season() == Season.WINTER) {
          assertThat(w.type()).isNotEqualTo(WeatherType.RAIN);
        } else {
          assertThat(w.type()).isNotEqualTo(WeatherType.SNOW);
        }
        sawSnow |= w.type() == WeatherType.SNOW;
        sawRain |= w.type() == WeatherType.RAIN;
      }
    }
    assertThat(sawSnow).isTrue();
    assertThat(sawRain).isTrue();
  }

  @Test
  void 도시의_비와_눈은_계절마다_약_20퍼센트다() {
    Map<Season, Integer> total = new EnumMap<>(Season.class);
    Map<Season, Integer> precipitation = new EnumMap<>(Season.class);
    for (long day = 0; day < DAYS; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        Weather w = WeatherCalculator.at("TS_CITY", CITY, time(day, slot));
        total.merge(w.season(), 1, Integer::sum);
        if (w.type() != WeatherType.CLEAR) {
          precipitation.merge(w.season(), 1, Integer::sum);
        }
      }
    }
    for (Season season : Season.values()) {
      double ratio = precipitation.get(season) / (double) total.get(season);
      assertThat(ratio).as(season.name()).isBetween(0.17, 0.24);
    }
  }

  @Test
  void 숲은_겨울에도_여름으로_보이고_눈이_오지_않는다() {
    for (long day = 0; day < DAYS; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        Weather w = WeatherCalculator.at("TS_FOREST", FOREST, time(day, slot));
        assertThat(w.season()).isNotEqualTo(Season.WINTER);
        assertThat(w.type()).isNotEqualTo(WeatherType.SNOW);
        if (Season.at(day) == Season.WINTER) {
          assertThat(w.season()).isEqualTo(Season.SUMMER);
        }
      }
    }
  }

  @Test
  void 숲의_비는_약_40퍼센트다() {
    int total = 0;
    int rain = 0;
    for (long day = 0; day < DAYS; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        total++;
        if (WeatherCalculator.at("TS_FOREST", FOREST, time(day, slot)).type()
            == WeatherType.RAIN) {
          rain++;
        }
      }
    }
    assertThat(rain / (double) total).isBetween(0.36, 0.44);
  }

  @Test
  void 프로필이_다르면_같은_시각에도_날씨가_독립적으로_정해진다() {
    int differ = 0;
    for (long day = 0; day < 100; day++) {
      Weather a = WeatherCalculator.at("TS_A", CITY, time(day, TimeSlot.NOON));
      Weather b = WeatherCalculator.at("TS_B", CITY, time(day, TimeSlot.NOON));
      if (a.type() != b.type()) {
        differ++;
      }
    }
    assertThat(differ).isGreaterThan(5);
  }

  @Test
  void 규칙이_없는_계절이면_예외() {
    WeatherRules empty = new WeatherRules(Map.of(), Map.of());

    assertThatThrownBy(() -> WeatherCalculator.at("TS_X", empty, time(0, TimeSlot.DAWN)))
        .isInstanceOf(IllegalStateException.class);
  }


  @Test
  void 규칙의_나열_순서가_달라도_결과가_같다() {
    WeatherRules reversed = reversedOrder(CITY);

    for (long day = 0; day < 300; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        assertThat(WeatherCalculator.at("TS_CITY", reversed, time(day, slot)))
            .isEqualTo(WeatherCalculator.at("TS_CITY", CITY, time(day, slot)));
      }
    }
  }

}