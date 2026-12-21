package com.overlay.overlay.game.core.content.load;

import static com.overlay.overlay.game.core.content.load.ContentTestYaml.VALID;
import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.entity.GameWeatherProfile;
import com.overlay.overlay.game.core.content.entity.GameZone;
import com.overlay.overlay.game.core.content.entity.PlaceKind;
import com.overlay.overlay.game.core.content.repository.GameCodexCategoryRepository;
import com.overlay.overlay.game.core.content.repository.GameEntryRepository;
import com.overlay.overlay.game.core.content.repository.GameNpcRepository;
import com.overlay.overlay.game.core.content.repository.GameNpcSpotRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceLinkRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameWeatherProfileRepository;
import com.overlay.overlay.game.core.content.repository.GameWeatherRuleRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@TestPropertySource(properties = "game.enabled=true")
@Transactional
class ContentSyncServiceTest extends IntegrationTestSupport {

  @Autowired
  ContentSyncService syncService;
  @Autowired
  GameZoneRepository zoneRepository;
  @Autowired
  GameCodexCategoryRepository categoryRepository;
  @Autowired
  GamePlaceRepository placeRepository;
  @Autowired
  GamePlaceLinkRepository linkRepository;
  @Autowired
  GameNpcRepository npcRepository;
  @Autowired
  GameNpcSpotRepository spotRepository;
  @Autowired
  GameEntryRepository entryRepository;
  @Autowired
  GameWeatherProfileRepository weatherProfileRepository;
  @Autowired
  GameWeatherRuleRepository weatherRuleRepository;

  private ContentSet parse(String yaml) {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(yaml));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    return set;
  }

  private Long zoneId() {
    GameZone zone = zoneRepository.findByCode("TS").orElseThrow();
    return zone.getId();
  }

  private Map<String, GamePlace> placesByCode() {
    Map<String, GamePlace> map = new HashMap<>();
    for (GamePlace p : placeRepository.findByZoneId(zoneId())) {
      map.put(p.getCode(), p);
    }
    return map;
  }

  private List<Long> placeIds() {
    return placeRepository.findByZoneId(zoneId()).stream().map(GamePlace::getId).toList();
  }

  private List<Long> npcIds() {
    return npcRepository.findByZoneId(zoneId()).stream().map(GameNpc::getId).toList();
  }

  private Map<String, GameWeatherProfile> profilesByCode() {
    Map<String, GameWeatherProfile> map = new HashMap<>();
    for (GameWeatherProfile p : weatherProfileRepository.findByZoneId(zoneId())) {
      map.put(p.getCode(), p);
    }
    return map;
  }

  @Test
  void 처음_반영하면_모든_콘텐츠가_들어간다() {
    syncService.sync(parse(VALID));

    Map<String, GamePlace> places = placesByCode();
    assertThat(places).hasSize(5);   // 장소 2 + 구역 단계 3 + 숨김 단계 1 포함 아님 (아래 참고)
    assertThat(places.get("TS_LAB_S1").getKind()).isEqualTo(PlaceKind.STAGE);
    assertThat(places.get("TS_LAB_S1").getAreaId()).isNotNull();
    assertThat(places.get("TS_LAB_S1").getStageOrder()).isEqualTo(10);
    assertThat(places.get("TS_LAB_HID").isHidden()).isTrue();
    assertThat(places.get("TS_TOWN").getAreaId()).isNull();

    assertThat(categoryRepository.findByZoneId(zoneId())).hasSize(1);
    assertThat(linkRepository.findByFromPlaceIdIn(placeIds())).hasSize(4);
    assertThat(npcRepository.findByZoneId(zoneId())).hasSize(2);
    assertThat(spotRepository.findByNpcIdIn(npcIds())).hasSize(2);
    assertThat(entryRepository.findByZoneId(zoneId())).hasSize(1);
    assertThat(entryRepository.findByZoneId(zoneId()).get(0).getAttributes())
        .contains("\"hp\":12");
  }

  @Test
  void 같은_내용을_다시_반영해도_중복되지_않고_같은_행을_갱신한다() {
    syncService.sync(parse(VALID));
    Map<String, Long> idsBefore = new HashMap<>();
    placesByCode().forEach((code, p) -> idsBefore.put(code, p.getId()));

    syncService.sync(parse(VALID));

    Map<String, GamePlace> after = placesByCode();
    assertThat(after).hasSize(5);
    after.forEach((code, p) -> assertThat(p.getId()).isEqualTo(idsBefore.get(code)));
    assertThat(linkRepository.findByFromPlaceIdIn(placeIds())).hasSize(4);
    assertThat(spotRepository.findByNpcIdIn(npcIds())).hasSize(2);
    assertThat(entryRepository.findByZoneId(zoneId())).hasSize(1);
  }

  @Test
  void 단계_이름을_바꿔도_같은_행이고_이름만_바뀐다() {
    syncService.sync(parse(VALID));
    Long before = placesByCode().get("TS_LAB_S1").getId();

    syncService.sync(parse(VALID.replace("name: 상층,", "name: 상층 1,")));

    GamePlace s1 = placesByCode().get("TS_LAB_S1");
    assertThat(s1.getId()).isEqualTo(before);
    assertThat(s1.getName()).isEqualTo("상층 1");
  }

  @Test
  void yaml에서_사라진_항목은_삭제하지_않고_비활성이_된다() {
    syncService.sync(parse(VALID));

    String reduced = """
        zone: {code: TS, name: 테스트}
        places:
          - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
        """;
    syncService.sync(parse(reduced));

    Map<String, GamePlace> places = placesByCode();
    assertThat(places).hasSize(5);
    assertThat(places.get("TS_TOWN").isActive()).isTrue();
    assertThat(places.get("TS_TAVERN").isActive()).isFalse();
    assertThat(places.get("TS_LAB_S1").isActive()).isFalse();
    assertThat(entryRepository.findByZoneId(zoneId()).get(0).isActive()).isFalse();
    assertThat(npcRepository.findByZoneId(zoneId())).allMatch(n -> !n.isActive());
    assertThat(linkRepository.findByFromPlaceIdIn(placeIds())).isEmpty();
    assertThat(spotRepository.findByNpcIdIn(npcIds())).isEmpty();
  }



  @Test
  void 날씨_프로필이_장소와_단계에_연결되고_구역은_기본값을_준다() {
    syncService.sync(parse(VALID));

    Map<String, GamePlace> places = placesByCode();
    Map<String, GameWeatherProfile> profiles = profilesByCode();
    assertThat(places.get("TS_TOWN").getWeatherProfileId())
        .isEqualTo(profiles.get("TS_WEATHER_CITY").getId());
    assertThat(places.get("TS_LAB_S1").getWeatherProfileId())
        .isEqualTo(profiles.get("TS_WEATHER_FOREST").getId());
    assertThat(places.get("TS_LAB_S2").getWeatherProfileId()).isNull();
    assertThat(places.get("TS_TAVERN").getWeatherProfileId()).isNull();
    assertThat(profiles.get("TS_WEATHER_FOREST").getSeasonRemap()).isEqualTo("WINTER:SUMMER");
  }

  @Test
  void 같은_내용을_다시_반영해도_날씨_규칙이_중복되지_않는다() {
    syncService.sync(parse(VALID));
    syncService.sync(parse(VALID));

    List<Long> profileIds = profilesByCode().values().stream()
        .map(GameWeatherProfile::getId).toList();
    // 도시 8줄(4계절 x 2) + 숲 6줄(3계절 x 2)
    assertThat(weatherRuleRepository.findByProfileIdIn(profileIds)).hasSize(14);
  }

  @Test
  void 사라진_날씨_프로필은_비활성이_되고_규칙이_정리된다() {
    syncService.sync(parse(VALID));
    List<Long> profileIds = profilesByCode().values().stream()
        .map(GameWeatherProfile::getId).toList();

    String reduced = """
        zone: {code: TS, name: 테스트}
        places:
          - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
        """;
    syncService.sync(parse(reduced));

    assertThat(profilesByCode().values()).allMatch(p -> !p.isActive());
    assertThat(weatherRuleRepository.findByProfileIdIn(profileIds)).isEmpty();
    assertThat(placesByCode().get("TS_TOWN").getWeatherProfileId()).isNull();
  }

}