package com.overlay.overlay.game.core.chat;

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

// 아바타가 NPC 와 한 구간 동안 대화한 횟수
@Entity
@Table(name = "game_npc_chat_counters")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameNpcChatCounter {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(name = "npc_id", nullable = false)
  private Long npcId;

  @Column(name = "window_index", nullable = false)
  private long windowIndex;

  @Column(nullable = false)
  private int used;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public void use() {
    this.used += 1;
    this.updatedAt = LocalDateTime.now();
  }

  // 대화에 실패했을 때 횟수를 돌려준다. 0 밑으로는 내려가지 않는다
  public void giveBack() {
    if (this.used > 0) {
      this.used -= 1;
      this.updatedAt = LocalDateTime.now();
    }
  }
}