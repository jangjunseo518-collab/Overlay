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

// 게임 세계관 구역(아스텔사가, 마법생물 국립차원, 크로싱 레인)
@Entity
@Table(name = "game_zones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameZone {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 40)
  private String code;

  @Column(nullable = false, length = 100)
  private String name;

  // 기존 worlds 와의 연결. 아직 비어 있을 수 있다
  @Column(name = "world_id")
  private Long worldId;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameZone create(String code, String name) {
    GameZone z = new GameZone();
    z.code = code;
    z.apply(name);
    return z;
  }

  public void apply(String name) {
    this.name = name;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }
}