package com.overlay.overlay.dm.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "dm_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DmMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "conversation_id", nullable = false)
  private Long conversationId;

  @Column(name = "sender_avatar_id")
  private Long senderAvatarId;

  @Column(nullable = false, length = 1000)
  private String content;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public static DmMessage create(Long conversationId, Long senderAvatarId, String content) {
    DmMessage m = new DmMessage();
    m.conversationId = conversationId;
    m.senderAvatarId = senderAvatarId;
    m.content = content;
    m.createdAt = LocalDateTime.now();
    return m;
  }
}