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

  // 기존 SNS 세계관(worlds)과의 연결. yaml 의 world_id 가 원본이다
  @Column(name = "world_id")
  private Long worldId;

  // 처음 들어온 아바타가 서는 장소. yaml 의 start_place 가 원본이다
  @Column(name = "start_place_id")
  private Long startPlaceId;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameZone create(String code, String name) {
    GameZone z = new GameZone();
    z.code = code;
    z.apply(name, null);
    return z;
  }

  public void apply(String name, Long worldId) {
    this.name = name;
    this.worldId = worldId;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void assignStartPlace(Long placeId) {
    this.startPlaceId = placeId;
    this.updatedAt = LocalDateTime.now();
  }
}