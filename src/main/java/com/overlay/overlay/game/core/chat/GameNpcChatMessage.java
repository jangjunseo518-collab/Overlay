package com.overlay.overlay.game.core.chat;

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

// 아바타와 NPC 가 주고받은 한 줄
@Entity
@Table(name = "game_npc_chat_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameNpcChatMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(name = "npc_id", nullable = false)
  private Long npcId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private ChatRole role;

  @Column(nullable = false, length = 1000)
  private String text;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public static GameNpcChatMessage create(Long avatarId, Long npcId, ChatRole role, String text) {
    GameNpcChatMessage m = new GameNpcChatMessage();
    m.avatarId = avatarId;
    m.npcId = npcId;
    m.role = role;
    m.text = text;
    m.createdAt = LocalDateTime.now();
    return m;
  }
}