package com.overlay.overlay.game.core.content.load;

import com.overlay.overlay.game.core.content.entity.NpcMobility;
import com.overlay.overlay.game.core.content.entity.PlaceKind;
import java.util.List;
import java.util.Map;

// yaml 에서 읽어 낸 한 세계관(zone)의 콘텐츠 전체. 로더와 검증, 반영이 이 객체를 주고받는다
public record ContentSet(
    ZoneDef zone,
    List<CategoryDef> categories,
    List<AreaDef> areas,
    List<PlaceDef> places,
    List<LinkDef> links,
    List<NpcDef> npcs,
    List<EntryDef> entries) {

  public record ZoneDef(String code, String name) {

  }

  // 도감 위치. order 는 비어 있을 수 있다
  public record CodexRef(String category, Integer order) {

  }

  public record CategoryDef(String code, String name, int order) {

  }

  public record StageDef(String code, String name, int order, String description, int minLevel,
                         boolean hidden, String imageKey, CodexRef codex) {

  }

  public record AreaDef(String code, String name, int stageMoveAp, List<StageDef> stages) {

  }

  public record PlaceDef(String code, String name, PlaceKind kind, String description,
                         int minLevel, String imageKey, CodexRef codex) {

  }

  public record LinkDef(String from, String to, int ap, boolean twoWay) {

  }

  public record SpotDef(String place, int weight) {

  }

  public record NpcDef(String code, String name, Long avatarId, String home,
                       NpcMobility mobility, String description, String farewell,
                       String imageKey, List<SpotDef> spots) {

  }

  public record EntryDef(String code, String kind, String name, String description,
                         String rarity, String imageKey, CodexRef codex,
                         Map<String, Object> attributes) {

  }
}