package com.overlay.overlay.avatar.entity;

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

// 사용자 캐릭터가 봇에게 직접 남긴 소개. (캐릭터, 봇)당 하나
@Entity
@Table(name = "bot_notes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BotNote {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(name = "bot_avatar_id", nullable = false)
  private Long botAvatarId;

  @Column(nullable = false, length = 200)
  private String note;

  // true면 봇이 공개 글·댓글에서도 이 내용을 쓸 수 있다
  @Column(name = "public_allowed", nullable = false)
  private boolean publicAllowed;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static BotNote create(Long avatarId, Long botAvatarId, String note,
      boolean publicAllowed) {
    BotNote n = new BotNote();
    n.avatarId = avatarId;
    n.botAvatarId = botAvatarId;
    n.note = note;
    n.publicAllowed = publicAllowed;
    n.updatedAt = LocalDateTime.now();
    return n;
  }

  public void update(String note, boolean publicAllowed) {
    this.note = note;
    this.publicAllowed = publicAllowed;
    this.updatedAt = LocalDateTime.now();
  }
}