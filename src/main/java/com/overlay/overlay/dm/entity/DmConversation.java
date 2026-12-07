package com.overlay.overlay.dm.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "dm_conversations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DmConversation {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_low_id")
  private Long avatarLowId;

  @Column(name = "avatar_high_id")
  private Long avatarHighId;

  @Column(name = "low_left", nullable = false)
  private boolean lowLeft;

  @Column(name = "high_left", nullable = false)
  private boolean highLeft;

  @Column(name = "low_visible_from_id", nullable = false)
  private long lowVisibleFromId;

  @Column(name = "high_visible_from_id", nullable = false)
  private long highVisibleFromId;

  @Column(name = "low_last_read_id", nullable = false)
  private long lowLastReadId;

  @Column(name = "high_last_read_id", nullable = false)
  private long highLastReadId;

  @Column(name = "last_message_at")
  private LocalDateTime lastMessageAt;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public static DmConversation create(Long avatarAId, Long avatarBId) {
    DmConversation c = new DmConversation();
    // 항상 작은 ID가 low, 큰 ID가 high
    c.avatarLowId = Math.min(avatarAId, avatarBId);
    c.avatarHighId = Math.max(avatarAId, avatarBId);
    c.createdAt = LocalDateTime.now();
    return c;
  }
}