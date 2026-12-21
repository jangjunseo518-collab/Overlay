package com.overlay.overlay.game.core.scene;

import java.util.List;

// 화면에 그릴 "지금 이 장소의 모습" 한 벌. weather 는 실내면 null
public record SceneResponse(
    String zoneCode,
    String zoneName,
    PlaceInfo place,
    TimeInfo time,
    WeatherInfo weather,
    List<NpcInfo> npcs,
    List<ExitInfo> exits,
    PlayerInfo player) {

  public record PlaceInfo(String code, String name, String kind, String description,
                          String imageKey) {

  }

  // slot: 게임 시간대 이름 (예: NOON)
  public record TimeInfo(long dayIndex, String slot) {

  }

  public record WeatherInfo(String season, String type) {

  }

  // greeting: 이 NPC 가 지금 건네는 인사말 (없으면 null)
  public record NpcInfo(String code, String name, String description, String imageKey,
                        String greeting) {

  }

  // locked 가 true 면 레벨이 모자라 갈 수 없다
  public record ExitInfo(String placeCode, String name, int apCost, int minLevel,
                         boolean locked) {

  }

  // expInLevel: 이번 레벨에서 모은 경험치, expToNext: 이번 레벨을 채우는 데 필요한 양 (만렙이면 0)
  public record PlayerInfo(int level, long exp, long expInLevel, long expToNext, int ap) {

  }
}