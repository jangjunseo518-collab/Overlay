package com.overlay.overlay.avatar.entity;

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

// 이미 점수를 받은 행동 기록. (캐릭터, 봇, 행동, 대상)당 한 번만 점수를 준다
@Entity
@Table(name = "bot_affinity_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BotAffinityLog {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(name = "bot_avatar_id", nullable = false)
  private Long botAvatarId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private AffinityAction action;

  @Column(name = "target_key", nullable = false)
  private long targetKey;

  @Column(nullable = false)
  private int points;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public static BotAffinityLog create(Long avatarId, Long botAvatarId, AffinityAction action,
      long targetKey, int points, LocalDateTime now) {
    BotAffinityLog log = new BotAffinityLog();
    log.avatarId = avatarId;
    log.botAvatarId = botAvatarId;
    log.action = action;
    log.targetKey = targetKey;
    log.points = points;
    log.createdAt = now;
    return log;
  }
}