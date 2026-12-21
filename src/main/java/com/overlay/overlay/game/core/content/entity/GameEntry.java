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

// 아이템, 몬스터, 마법생물, 작물, 물고기, 도구 등. 종류는 kind 문자열로 구분한다
@Entity
@Table(name = "game_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameEntry {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 60)
  private String code;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(nullable = false, length = 30)
  private String kind;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(nullable = false, length = 2000)
  private String description;

  @Column(length = 20)
  private String rarity;

  @Column(name = "image_key", length = 100)
  private String imageKey;

  @Column(name = "codex_category_id")
  private Long codexCategoryId;

  @Column(name = "codex_order")
  private Integer codexOrder;

  // 종류별 능력치 등 세계관마다 다른 값 (JSON 문자열)
  @Column(nullable = false, length = 4000)
  private String attributes;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameEntry create(String code, Long zoneId) {
    GameEntry e = new GameEntry();
    e.code = code;
    e.zoneId = zoneId;
    return e;
  }

  public void apply(String kind, String name, String description, String rarity,
      String imageKey, Long codexCategoryId, Integer codexOrder, String attributes) {
    this.kind = kind;
    this.name = name;
    this.description = description;
    this.rarity = rarity;
    this.imageKey = imageKey;
    this.codexCategoryId = codexCategoryId;
    this.codexOrder = codexOrder;
    this.attributes = attributes;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void deactivate() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }
}