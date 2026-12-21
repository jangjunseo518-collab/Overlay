package com.overlay.overlay.game.core.content.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 날씨 프로필. 장소가 이 프로필을 가리키면 그 장소의 계절과 날씨가 규칙대로 정해진다
@Entity
@Table(name = "game_weather_profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameWeatherProfile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 60)
  private String code;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(nullable = false, length = 100)
  private String name;

  // 예: "WINTER:SUMMER". SeasonRemapCodec 으로 읽고 쓴다
  @Column(name = "season_remap", nullable = false, length = 100)
  private String seasonRemap;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameWeatherProfile create(String code, Long zoneId) {
    GameWeatherProfile p = new GameWeatherProfile();
    p.code = code;
    p.zoneId = zoneId;
    return p;
  }

  public void apply(String name, String seasonRemap) {
    this.name = name;
    this.seasonRemap = seasonRemap;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void deactivate() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }
}