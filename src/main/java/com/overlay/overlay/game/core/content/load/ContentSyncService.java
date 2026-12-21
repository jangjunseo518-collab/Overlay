package com.overlay.overlay.game.core.content.load;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GameArea;
import com.overlay.overlay.game.core.content.entity.GameCodexCategory;
import com.overlay.overlay.game.core.content.entity.GameEntry;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GameNpcSpot;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.entity.GamePlaceLink;
import com.overlay.overlay.game.core.content.entity.GameWeatherProfile;
import com.overlay.overlay.game.core.content.entity.GameWeatherRule;
import com.overlay.overlay.game.core.content.entity.GameZone;
import com.overlay.overlay.game.core.content.entity.PlaceKind;
import com.overlay.overlay.game.core.content.load.ContentSet.AreaDef;
import com.overlay.overlay.game.core.content.load.ContentSet.CategoryDef;
import com.overlay.overlay.game.core.content.load.ContentSet.CodexRef;
import com.overlay.overlay.game.core.content.load.ContentSet.EntryDef;
import com.overlay.overlay.game.core.content.load.ContentSet.LinkDef;
import com.overlay.overlay.game.core.content.load.ContentSet.NpcDef;
import com.overlay.overlay.game.core.content.load.ContentSet.PlaceDef;
import com.overlay.overlay.game.core.content.load.ContentSet.RuleDef;
import com.overlay.overlay.game.core.content.load.ContentSet.SpotDef;
import com.overlay.overlay.game.core.content.load.ContentSet.StageDef;
import com.overlay.overlay.game.core.content.load.ContentSet.WeatherProfileDef;
import com.overlay.overlay.game.core.content.repository.GameAreaRepository;
import com.overlay.overlay.game.core.content.repository.GameCodexCategoryRepository;
import com.overlay.overlay.game.core.content.repository.GameEntryRepository;
import com.overlay.overlay.game.core.content.repository.GameNpcRepository;
import com.overlay.overlay.game.core.content.repository.GameNpcSpotRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceLinkRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameWeatherProfileRepository;
import com.overlay.overlay.game.core.content.repository.GameWeatherRuleRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.game.core.weather.Season;
import com.overlay.overlay.game.core.weather.SeasonRemapCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.overlay.overlay.game.core.content.entity.GameNpcLine;
import com.overlay.overlay.game.core.content.entity.NpcLineKind;
import com.overlay.overlay.game.core.content.repository.GameNpcLineRepository;

// 검증을 통과한 ContentSet 을 DB 에 반영한다. 한 트랜잭션이라 중간에 실패하면 전부 되돌아간다.
// - code 가 같은 항목은 내용을 갱신하고, 없으면 새로 만든다
// - yaml 에서 사라진 항목은 지우지 않고 active=false 로 바꾼다
// - 이동 경로, NPC 후보 장소, 날씨 규칙은 code 가 없어서, 이 세계관 것을 지우고 다시 만든다
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class ContentSyncService {

  private final GameZoneRepository zoneRepository;
  private final GameCodexCategoryRepository categoryRepository;
  private final GameWeatherProfileRepository weatherProfileRepository;
  private final GameWeatherRuleRepository weatherRuleRepository;
  private final GameAreaRepository areaRepository;
  private final GamePlaceRepository placeRepository;
  private final GamePlaceLinkRepository linkRepository;
  private final GameNpcRepository npcRepository;
  private final GameNpcSpotRepository spotRepository;
  private final GameNpcLineRepository lineRepository;
  private final GameEntryRepository entryRepository;

  @Transactional
  public void sync(ContentSet set) {
    GameZone zone = zoneRepository.findByCode(set.zone().code())
        .orElseGet(() -> GameZone.create(set.zone().code(), set.zone().name()));
    zone.apply(set.zone().name(), set.zone().worldId());
    zone = zoneRepository.save(zone);
    Long zoneId = zone.getId();

    Map<String, GameCodexCategory> categories = syncCategories(zoneId, set);
    Map<String, GameWeatherProfile> profiles = syncWeatherProfiles(zoneId, set);
    Map<String, GameArea> areas = syncAreas(zoneId, set);
    Map<String, GamePlace> places = syncPlaces(zoneId, set, categories, areas, profiles);
    zone.assignStartPlace(set.zone().startPlace() == null
        ? null : places.get(set.zone().startPlace()).getId());
    syncLinks(zoneId, set, places);
    Map<String, GameNpc> npcs = syncNpcs(zoneId, set, places);
    syncSpots(zoneId, set, npcs, places);
    syncLines(zoneId, set, npcs);
    syncEntries(zoneId, set, categories);
  }

  private Map<String, GameCodexCategory> syncCategories(Long zoneId, ContentSet set) {
    Map<String, GameCodexCategory> existing = new HashMap<>();
    for (GameCodexCategory c : categoryRepository.findByZoneId(zoneId)) {
      existing.put(c.getCode(), c);
    }
    Map<String, GameCodexCategory> result = new HashMap<>();
    for (CategoryDef d : set.categories()) {
      GameCodexCategory c = existing.get(d.code());
      if (c == null) {
        c = GameCodexCategory.create(d.code(), zoneId);
      }
      c.apply(d.name(), d.order());
      result.put(d.code(), categoryRepository.save(c));
    }
    for (GameCodexCategory c : existing.values()) {
      if (c.isActive() && !result.containsKey(c.getCode())) {
        c.deactivate();
      }
    }
    return result;
  }

  private Map<String, GameWeatherProfile> syncWeatherProfiles(Long zoneId, ContentSet set) {
    Map<String, GameWeatherProfile> existing = new HashMap<>();
    for (GameWeatherProfile p : weatherProfileRepository.findByZoneId(zoneId)) {
      existing.put(p.getCode(), p);
    }
    Map<String, GameWeatherProfile> result = new HashMap<>();
    for (WeatherProfileDef d : set.weatherProfiles()) {
      GameWeatherProfile p = existing.get(d.code());
      if (p == null) {
        p = GameWeatherProfile.create(d.code(), zoneId);
      }
      p.apply(d.name(), SeasonRemapCodec.format(d.seasonRemap()));
      result.put(d.code(), weatherProfileRepository.save(p));
    }
    for (GameWeatherProfile p : existing.values()) {
      if (p.isActive() && !result.containsKey(p.getCode())) {
        p.deactivate();
      }
    }

    // 규칙은 code 가 없어서 이 세계관 것을 지우고 다시 만든다
    List<Long> existingIds = existing.values().stream().map(GameWeatherProfile::getId).toList();
    if (!existingIds.isEmpty()) {
      weatherRuleRepository.deleteAllInBatch(
          weatherRuleRepository.findByProfileIdIn(existingIds));
    }
    for (WeatherProfileDef d : set.weatherProfiles()) {
      Long profileId = result.get(d.code()).getId();
      for (RuleDef rule : d.rules()) {
        for (Season season : rule.seasons()) {
          for (var weight : rule.weights().entrySet()) {
            weatherRuleRepository.save(GameWeatherRule.create(profileId, season,
                weight.getKey(), weight.getValue()));
          }
        }
      }
    }
    return result;
  }

  private Map<String, GameArea> syncAreas(Long zoneId, ContentSet set) {
    Map<String, GameArea> existing = new HashMap<>();
    for (GameArea a : areaRepository.findByZoneId(zoneId)) {
      existing.put(a.getCode(), a);
    }
    Map<String, GameArea> result = new HashMap<>();
    for (AreaDef d : set.areas()) {
      GameArea a = existing.get(d.code());
      if (a == null) {
        a = GameArea.create(d.code(), zoneId);
      }
      a.apply(d.name(), d.stageMoveAp());
      result.put(d.code(), areaRepository.save(a));
    }
    for (GameArea a : existing.values()) {
      if (a.isActive() && !result.containsKey(a.getCode())) {
        a.deactivate();
      }
    }
    return result;
  }

  private Map<String, GamePlace> syncPlaces(Long zoneId, ContentSet set,
      Map<String, GameCodexCategory> categories, Map<String, GameArea> areas,
      Map<String, GameWeatherProfile> profiles) {
    Map<String, GamePlace> existing = new HashMap<>();
    for (GamePlace p : placeRepository.findByZoneId(zoneId)) {
      existing.put(p.getCode(), p);
    }
    Map<String, GamePlace> result = new HashMap<>();

    for (PlaceDef d : set.places()) {
      GamePlace p = existing.get(d.code());
      if (p == null) {
        p = GamePlace.create(d.code(), zoneId);
      }
      p.apply(null, null, d.kind(), d.name(), d.description(), d.minLevel(), false,
          d.imageKey(), categoryId(d.codex(), categories), codexOrder(d.codex()),
          weatherId(d.weather(), profiles));
      result.put(d.code(), placeRepository.save(p));
    }

    for (AreaDef a : set.areas()) {
      Long areaId = areas.get(a.code()).getId();
      for (StageDef s : a.stages()) {
        GamePlace p = existing.get(s.code());
        if (p == null) {
          p = GamePlace.create(s.code(), zoneId);
        }
        // 단계에 따로 적은 날씨가 없으면 구역의 기본 날씨를 따른다
        String weather = s.weather() != null ? s.weather() : a.weather();
        p.apply(areaId, s.order(), PlaceKind.STAGE, s.name(), s.description(), s.minLevel(),
            s.hidden(), s.imageKey(), categoryId(s.codex(), categories), codexOrder(s.codex()),
            weatherId(weather, profiles));
        result.put(s.code(), placeRepository.save(p));
      }
    }

    for (GamePlace p : existing.values()) {
      if (p.isActive() && !result.containsKey(p.getCode())) {
        p.deactivate();
      }
    }
    return result;
  }

  // 대사는 code 가 없어서, 이 세계관 NPC 들의 대사를 지우고 yaml 대로 다시 만든다
  private void syncLines(Long zoneId, ContentSet set, Map<String, GameNpc> npcs) {
    List<Long> zoneNpcIds = npcRepository.findByZoneId(zoneId).stream()
        .map(GameNpc::getId).toList();
    if (!zoneNpcIds.isEmpty()) {
      lineRepository.deleteAllInBatch(lineRepository.findByNpcIdInOrderByIdAsc(zoneNpcIds));
    }
    for (NpcDef n : set.npcs()) {
      Long npcId = npcs.get(n.code()).getId();
      for (String text : n.greetings()) {
        lineRepository.save(GameNpcLine.create(npcId, NpcLineKind.GREETING, text));
      }
      for (String text : n.busyLines()) {
        lineRepository.save(GameNpcLine.create(npcId, NpcLineKind.BUSY, text));
      }
    }
  }

  private void syncLinks(Long zoneId, ContentSet set, Map<String, GamePlace> places) {
    List<Long> zonePlaceIds = placeRepository.findByZoneId(zoneId).stream()
        .map(GamePlace::getId).toList();
    if (!zonePlaceIds.isEmpty()) {
      linkRepository.deleteAllInBatch(linkRepository.findByFromPlaceIdIn(zonePlaceIds));
    }
    for (LinkDef d : set.links()) {
      Long from = places.get(d.from()).getId();
      Long to = places.get(d.to()).getId();
      linkRepository.save(GamePlaceLink.create(from, to, d.ap()));
      if (d.twoWay()) {
        linkRepository.save(GamePlaceLink.create(to, from, d.ap()));
      }
    }
  }

  private Map<String, GameNpc> syncNpcs(Long zoneId, ContentSet set,
      Map<String, GamePlace> places) {
    Map<String, GameNpc> existing = new HashMap<>();
    for (GameNpc n : npcRepository.findByZoneId(zoneId)) {
      existing.put(n.getCode(), n);
    }
    Map<String, GameNpc> result = new HashMap<>();
    for (NpcDef d : set.npcs()) {
      GameNpc n = existing.get(d.code());
      if (n == null) {
        n = GameNpc.create(d.code(), zoneId);
      }
      n.apply(d.name(), d.avatarId(), places.get(d.home()).getId(), d.mobility(),
          d.description(), d.farewell(), d.imageKey());
      result.put(d.code(), npcRepository.save(n));
    }
    for (GameNpc n : existing.values()) {
      if (n.isActive() && !result.containsKey(n.getCode())) {
        n.deactivate();
      }
    }
    return result;
  }

  private void syncSpots(Long zoneId, ContentSet set, Map<String, GameNpc> npcs,
      Map<String, GamePlace> places) {
    List<Long> zoneNpcIds = npcRepository.findByZoneId(zoneId).stream()
        .map(GameNpc::getId).toList();
    if (!zoneNpcIds.isEmpty()) {
      spotRepository.deleteAllInBatch(spotRepository.findByNpcIdIn(zoneNpcIds));
    }
    for (NpcDef n : set.npcs()) {
      Long npcId = npcs.get(n.code()).getId();
      for (SpotDef s : n.spots()) {
        spotRepository.save(
            GameNpcSpot.create(npcId, places.get(s.place()).getId(), s.weight()));
      }
    }
  }

  private void syncEntries(Long zoneId, ContentSet set,
      Map<String, GameCodexCategory> categories) {
    Map<String, GameEntry> existing = new HashMap<>();
    for (GameEntry e : entryRepository.findByZoneId(zoneId)) {
      existing.put(e.getCode(), e);
    }
    Map<String, GameEntry> result = new HashMap<>();
    for (EntryDef d : set.entries()) {
      GameEntry e = existing.get(d.code());
      if (e == null) {
        e = GameEntry.create(d.code(), zoneId);
      }
      e.apply(d.kind(), d.name(), d.description(), d.rarity(), d.imageKey(),
          categoryId(d.codex(), categories), codexOrder(d.codex()),
          SimpleJson.write(d.attributes()));
      result.put(d.code(), entryRepository.save(e));
    }
    for (GameEntry e : existing.values()) {
      if (e.isActive() && !result.containsKey(e.getCode())) {
        e.deactivate();
      }
    }
  }

  private Long categoryId(CodexRef ref, Map<String, GameCodexCategory> categories) {
    return ref == null ? null : categories.get(ref.category()).getId();
  }

  private Integer codexOrder(CodexRef ref) {
    return ref == null ? null : ref.order();
  }

  private Long weatherId(String code, Map<String, GameWeatherProfile> profiles) {
    return code == null ? null : profiles.get(code).getId();
  }
}