package com.overlay.overlay.game.core.npc;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.game.core.content.entity.GameNpc;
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
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@TestPropertySource(properties = "game.enabled=true")
@Transactional
class NpcLocationServiceTest extends IntegrationTestSupport {

  private static final String YAML = """
      zone: {code: TS, name: 테스트}
      places:
        - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
        - {code: TS_TAVERN, name: 주점, kind: BUILDING, description: 시끌벅적한 곳}
        - {code: TS_PLAZA, name: 광장, kind: TOWN, description: 넓은 광장}
      npcs:
        - code: TS_NPC_A
          name: 갑
          home: TS_TOWN
          mobility: ROAMING
          description: 돌아다니는 사람
          farewell: 다음에 보자.
          spots:
            - {place: TS_TOWN, weight: 3}
            - {place: TS_TAVERN, weight: 1}
            - {place: TS_PLAZA, weight: 1}
        - code: TS_NPC_B
          name: 을
          home: TS_TAVERN
          mobility: STATIONARY
          description: 늘 있는 사람
          farewell: 또 오게.
      """;

  @Autowired
  ContentSyncService syncService;
  @Autowired
  NpcLocationService locationService;
  @Autowired
  GameZoneRepository zoneRepository;
  @Autowired
  GamePlaceRepository placeRepository;

  private Long zoneId;

  private ContentSet parse(String yaml) {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(yaml));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    return set;
  }

  private GameTime time(long day, TimeSlot slot) {
    return new GameTime(day, slot, day * TimeSlot.PER_DAY + slot.ordinal());
  }

  private Map<String, Long> placeIds() {
    Map<String, Long> ids = new HashMap<>();
    for (GamePlace p : placeRepository.findByZoneId(zoneId)) {
      ids.put(p.getCode(), p.getId());
    }
    return ids;
  }

  private Long placeOf(List<NpcLocationService.Presence> presences, String npcCode) {
    return presences.stream()
        .filter(p -> p.npc().getCode().equals(npcCode))
        .findFirst().orElseThrow().placeId();
  }

  @BeforeEach
  void 콘텐츠를_넣는다() {
    syncService.sync(parse(YAML));
    zoneId = zoneRepository.findByCode("TS").orElseThrow().getId();
  }

  @Test
  void 고정_NPC는_언제나_주점에_있고_돌아다니는_NPC는_후보_장소_중_한_곳에_있다() {
    Map<String, Long> ids = placeIds();

    for (long day = 0; day < 4; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        List<NpcLocationService.Presence> presences =
            locationService.presences(zoneId, time(day, slot));

        assertThat(presences).hasSize(2);
        assertThat(placeOf(presences, "TS_NPC_B")).isEqualTo(ids.get("TS_TAVERN"));
        assertThat(placeOf(presences, "TS_NPC_A")).isIn(
            ids.get("TS_TOWN"), ids.get("TS_TAVERN"), ids.get("TS_PLAZA"));
      }
    }
  }

  @Test
  void 정해진_시각의_위치는_계산기의_골든값과_같다() {
    // NpcLocatorTest 의 골든값(후보 TOWN 3, TAVERN 1, PLAZA 1 → 12일차 낮은 TAVERN)과 같아야 한다
    List<NpcLocationService.Presence> presences =
        locationService.presences(zoneId, time(12, TimeSlot.NOON));

    assertThat(placeOf(presences, "TS_NPC_A")).isEqualTo(placeIds().get("TS_TAVERN"));
  }

  @Test
  void 장소별로_그_자리에_있는_NPC만_돌려준다() {
    Map<String, Long> ids = placeIds();
    GameTime now = time(12, TimeSlot.NOON);

    List<GameNpc> atTavern = locationService.npcsAt(zoneId, ids.get("TS_TAVERN"), now);
    List<GameNpc> atTown = locationService.npcsAt(zoneId, ids.get("TS_TOWN"), now);

    assertThat(atTavern).extracting(GameNpc::getCode)
        .containsExactlyInAnyOrder("TS_NPC_A", "TS_NPC_B");
    assertThat(atTown).isEmpty();
  }

  @Test
  void yaml에서_사라진_NPC는_나타나지_않는다() {
    String reduced = """
        zone: {code: TS, name: 테스트}
        places:
          - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
        """;
    syncService.sync(parse(reduced));

    assertThat(locationService.presences(zoneId, time(12, TimeSlot.NOON))).isEmpty();
  }
}