package com.overlay.overlay.game.core.state;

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

// 아바타가 한 세계관에서 가진 상태. 레벨은 세계관마다 따로다
@Entity
@Table(name = "game_avatar_world_states")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameAvatarWorldState {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(name = "zone_id", nullable = false)
  private Long zoneId;

  @Column(nullable = false)
  private int level;

  // 처음부터 쌓인 누적 경험치
  @Column(nullable = false)
  private long exp;

  // 아직 한 번도 움직이지 않았으면 비어 있다
  @Column(name = "current_place_id")
  private Long currentPlaceId;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameAvatarWorldState create(Long avatarId, Long zoneId) {
    GameAvatarWorldState s = new GameAvatarWorldState();
    s.avatarId = avatarId;
    s.zoneId = zoneId;
    s.level = 1;
    s.exp = 0;
    s.createdAt = LocalDateTime.now();
    s.updatedAt = s.createdAt;
    return s;
  }

  public void applyProgress(int level, long exp) {
    this.level = level;
    this.exp = exp;
    this.updatedAt = LocalDateTime.now();
  }

  public void moveTo(Long placeId) {
    this.currentPlaceId = placeId;
    this.updatedAt = LocalDateTime.now();
  }
}