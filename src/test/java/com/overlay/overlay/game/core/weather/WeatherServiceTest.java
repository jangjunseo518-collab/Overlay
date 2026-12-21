package com.overlay.overlay.game.core.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.load.ContentParser;
import com.overlay.overlay.game.core.content.load.ContentSet;
import com.overlay.overlay.game.core.content.load.ContentSyncService;
import com.overlay.overlay.game.core.content.load.ContentValidator;
import com.overlay.overlay.game.core.content.load.ContentYamlReader;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.game.core.time.GameTime;
import com.overlay.overlay.game.core.time.TimeSlot;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@TestPropertySource(properties = "game.enabled=true")
@Transactional
class WeatherServiceTest extends IntegrationTestSupport {

  // 프로필 code 를 WeatherCalculatorTest 의 골든값과 같게 맞췄다 (TS_CITY, TS_FOREST)
  private static final String YAML = """
      zone: {code: TS, name: 테스트}
      weather_profiles:
        - code: TS_CITY
          name: 도시
          rules:
            - {seasons: [SPRING, SUMMER, AUTUMN], weights: {CLEAR: 80, RAIN: 20}}
            - {seasons: [WINTER], weights: {CLEAR: 80, SNOW: 20}}
        - code: TS_FOREST
          name: 숲
          season_remap: {WINTER: SUMMER}
          rules:
            - {seasons: [SPRING, SUMMER, AUTUMN], weights: {CLEAR: 60, RAIN: 40}}
      places:
        - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을, weather: TS_CITY}
        - {code: TS_TAVERN, name: 주점, kind: BUILDING, description: 시끌벅적한 곳}
      areas:
        - code: TS_WOODS
          name: 숲
          weather: TS_FOREST
          stages:
            - {code: TS_WOODS_S1, order: 10, name: 숲 초입, description: 초입이다}
            - {code: TS_WOODS_S2, order: 20, name: 깊은 숲, min_level: 3, description: 깊다, weather: TS_CITY}
      """;

  @Autowired
  ContentSyncService syncService;
  @Autowired
  WeatherService weatherService;
  @Autowired
  GameZoneRepository zoneRepository;
  @Autowired
  GamePlaceRepository placeRepository;

  private Map<String, Long> placeIds = new HashMap<>();

  @BeforeEach
  void 콘텐츠를_넣는다() {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(YAML));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    syncService.sync(set);

    Long zoneId = zoneRepository.findByCode("TS").orElseThrow().getId();
    placeIds = new HashMap<>();
    for (GamePlace p : placeRepository.findByZoneId(zoneId)) {
      placeIds.put(p.getCode(), p.getId());
    }
  }

  private GameTime time(long day, TimeSlot slot) {
    return new GameTime(day, slot, day * TimeSlot.PER_DAY + slot.ordinal());
  }

  @Test
  void 도시의_날씨는_프로필_규칙대로_나온다() {
    assertThat(weatherService.weatherAt(placeIds.get("TS_TOWN"), time(12, TimeSlot.AFTERNOON)))
        .contains(new Weather(Season.SPRING, WeatherType.RAIN));
    assertThat(weatherService.weatherAt(placeIds.get("TS_TOWN"), time(120, TimeSlot.NOON)))
        .contains(new Weather(Season.WINTER, WeatherType.SNOW));
  }

  @Test
  void 구역의_기본_프로필을_따르는_단계는_겨울에도_여름으로_보인다() {
    assertThat(weatherService.weatherAt(placeIds.get("TS_WOODS_S1"), time(120, TimeSlot.NIGHT)))
        .contains(new Weather(Season.SUMMER, WeatherType.RAIN));
  }

  @Test
  void 단계에_따로_지정한_프로필이_구역_기본값보다_우선한다() {
    assertThat(weatherService.weatherAt(placeIds.get("TS_WOODS_S2"), time(120, TimeSlot.NOON)))
        .contains(new Weather(Season.WINTER, WeatherType.SNOW));
  }

  @Test
  void 프로필이_없는_장소는_날씨가_없다() {
    assertThat(weatherService.weatherAt(placeIds.get("TS_TAVERN"), time(12, TimeSlot.NOON)))
        .isEqualTo(Optional.empty());
  }

  @Test
  void 존재하지_않는_장소는_예외() {
    assertThatThrownBy(() -> weatherService.weatherAt(-1L, time(0, TimeSlot.DAWN)))
        .isInstanceOf(IllegalArgumentException.class);
  }
}