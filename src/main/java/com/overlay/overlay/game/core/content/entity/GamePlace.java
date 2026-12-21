package com.overlay.overlay.game.core.content.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 장소. 구역 안의 단계면 areaId 와 stageOrder 가 함께 채워진다
@Entity
@Table(name = "game_places")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GamePlace {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 60)
  private String code;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(name = "area_id")
  private Long areaId;

  @Column(name = "stage_order")
  private Integer stageOrder;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private PlaceKind kind;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(nullable = false, length = 2000)
  private String description;

  @Column(name = "min_level", nullable = false)
  private int minLevel;

  @Column(nullable = false)
  private boolean hidden;

  @Column(name = "image_key", length = 100)
  private String imageKey;

  @Column(name = "codex_category_id")
  private Long codexCategoryId;

  @Column(name = "codex_order")
  private Integer codexOrder;

  // 비어 있으면 실내(날씨 없음)
  @Column(name = "weather_profile_id")
  private Long weatherProfileId;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GamePlace create(String code, Long zoneId) {
    GamePlace p = new GamePlace();
    p.code = code;
    p.zoneId = zoneId;
    return p;
  }

  public void apply(Long areaId, Integer stageOrder, PlaceKind kind, String name,
      String description, int minLevel, boolean hidden, String imageKey,
      Long codexCategoryId, Integer codexOrder, Long weatherProfileId) {
    this.areaId = areaId;
    this.stageOrder = stageOrder;
    this.kind = kind;
    this.name = name;
    this.description = description;
    this.minLevel = minLevel;
    this.hidden = hidden;
    this.imageKey = imageKey;
    this.codexCategoryId = codexCategoryId;
    this.codexOrder = codexOrder;
    this.weatherProfileId = weatherProfileId;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void deactivate() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }
}