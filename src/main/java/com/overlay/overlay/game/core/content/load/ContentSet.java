package com.overlay.overlay.game.core.content.load;

import com.overlay.overlay.game.core.content.entity.NpcMobility;
import com.overlay.overlay.game.core.content.entity.PlaceKind;
import com.overlay.overlay.game.core.weather.Season;
import com.overlay.overlay.game.core.weather.WeatherType;
import java.util.List;
import java.util.Map;

// yaml 에서 읽어 낸 한 세계관(zone)의 콘텐츠 전체. 로더와 검증, 반영이 이 객체를 주고받는다
public record ContentSet(
    ZoneDef zone,
    List<CategoryDef> categories,
    List<WeatherProfileDef> weatherProfiles,
    List<AreaDef> areas,
    List<PlaceDef> places,
    List<LinkDef> links,
    List<NpcDef> npcs,
    List<EntryDef> entries) {

  // worldId: 연결할 SNS 세계관 번호, startPlace: 처음 들어온 아바타가 서는 장소 code (둘 다 비어 있을 수 있다)
  public record ZoneDef(String code, String name, Long worldId, String startPlace) {

  }

  // 도감 위치. order 는 비어 있을 수 있다
  public record CodexRef(String category, Integer order) {

  }

  public record CategoryDef(String code, String name, int order) {

  }

  // 날씨 규칙 한 줄: 이 계절들에는 이 가중치로 날씨가 나온다
  public record RuleDef(List<Season> seasons, Map<WeatherType, Integer> weights) {

  }

  // seasonRemap: 이 프로필에서 계절을 다르게 보이게 하는 규칙 (예: 겨울이 없는 숲은 WINTER -> SUMMER)
  public record WeatherProfileDef(String code, String name, Map<Season, Season> seasonRemap,
                                  List<RuleDef> rules) {

  }

  // weather: 날씨 프로필 code. 비어 있으면 구역 기본값을 따르고, 그것도 없으면 실내(날씨 없음)
  public record StageDef(String code, String name, int order, String description, int minLevel,
                         boolean hidden, String imageKey, CodexRef codex, String weather) {

  }

  public record AreaDef(String code, String name, int stageMoveAp, List<StageDef> stages,
                        String weather) {

  }

  public record PlaceDef(String code, String name, PlaceKind kind, String description,
                         int minLevel, String imageKey, CodexRef codex, String weather) {

  }

  public record LinkDef(String from, String to, int ap, boolean twoWay) {

  }

  public record SpotDef(String place, int weight) {

  }

  // greetings: 장소에 들어왔을 때 건네는 인사말, busyLines: 바쁘다고 둘러대는 말 (둘 다 비어 있을 수 있다)
  public record NpcDef(String code, String name, Long avatarId, String home,
                       NpcMobility mobility, String description, String farewell,
                       String imageKey, List<SpotDef> spots,
                       List<String> greetings, List<String> busyLines) {

  }

  public record EntryDef(String code, String kind, String name, String description,
                         String rarity, String imageKey, CodexRef codex,
                         Map<String, Object> attributes) {

  }
}