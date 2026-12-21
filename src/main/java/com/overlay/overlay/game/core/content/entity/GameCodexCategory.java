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

// 세계관별 도감 분류
@Entity
@Table(name = "game_codex_categories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameCodexCategory {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 60)
  private String code;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(name = "sort_order", nullable = false)
  private int sortOrder;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameCodexCategory create(String code, Long zoneId) {
    GameCodexCategory c = new GameCodexCategory();
    c.code = code;
    c.zoneId = zoneId;
    return c;
  }

  public void apply(String name, int sortOrder) {
    this.name = name;
    this.sortOrder = sortOrder;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void deactivate() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }
}