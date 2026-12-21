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

@Entity
@Table(name = "game_npcs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameNpc {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 60)
  private String code;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(nullable = false, length = 100)
  private String name;

  // 봇 캐릭터와 연결된 NPC 면 그 아바타 id
  @Column(name = "avatar_id")
  private Long avatarId;

  @Column(name = "home_place_id", nullable = false)
  private Long homePlaceId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private NpcMobility mobility;

  @Column(nullable = false, length = 1000)
  private String description;

  @Column(name = "farewell_line", nullable = false, length = 300)
  private String farewellLine;

  @Column(name = "image_key", length = 100)
  private String imageKey;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameNpc create(String code, Long zoneId) {
    GameNpc n = new GameNpc();
    n.code = code;
    n.zoneId = zoneId;
    return n;
  }

  public void apply(String name, Long avatarId, Long homePlaceId, NpcMobility mobility,
      String description, String farewellLine, String imageKey) {
    this.name = name;
    this.avatarId = avatarId;
    this.homePlaceId = homePlaceId;
    this.mobility = mobility;
    this.description = description;
    this.farewellLine = farewellLine;
    this.imageKey = imageKey;
    this.active = true;
    this.updatedAt = LocalDateTime.now();
  }

  public void deactivate() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }
}