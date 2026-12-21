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

// 미궁, 숲, 던전 같은 구역. 안의 단계는 GamePlace 의 stageOrder 순서로 이어진다
@Entity
@Table(name = "game_areas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameArea {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 60)
  private String code;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(name = "stage_move_ap", nullable = false)
  private int stageMoveAp;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameArea create(String code, Long zoneId) {
    GameArea a = new GameArea();
    a.code = code;
    a.zoneId = zoneId;
    return a;
  }

  public void apply(String name, int stageMoveAp) {
    this.name = name;
    this.stageMoveAp = stageMoveAp;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void deactivate() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }
}