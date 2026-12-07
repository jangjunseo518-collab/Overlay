package com.overlay.overlay.dm.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@DynamicUpdate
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

  public boolean isParticipant(Long avatarId) {
    return avatarId.equals(avatarLowId) || avatarId.equals(avatarHighId);
  }

  private boolean isLowSide(Long avatarId) {
    return avatarId.equals(avatarLowId);
  }

  public boolean hasLeft(Long avatarId) {
    return isLowSide(avatarId) ? lowLeft : highLeft;
  }

  // 상대 캐릭터가 삭제됐거나(칸이 비어 있음) 방을 나간 경우
  public boolean isPartnerLeft(Long avatarId) {
    if (isLowSide(avatarId)) {
      return avatarHighId == null || highLeft;
    }
    return avatarLowId == null || lowLeft;
  }

  // 나갔던 쪽이 다시 메시지를 보내면 방을 되살린다
  public void reopen(Long avatarId) {
    if (isLowSide(avatarId)) {
      lowLeft = false;
    } else {
      highLeft = false;
    }
  }

  public void markRead(Long avatarId, long messageId) {
    if (isLowSide(avatarId)) {
      lowLastReadId = Math.max(lowLastReadId, messageId);
    } else {
      highLastReadId = Math.max(highLastReadId, messageId);
    }
  }

  // 메시지를 보낸 쪽은 그 시점까지의 대화를 읽은 것으로 본다
  public void onMessageSent(Long senderAvatarId, long messageId, LocalDateTime sentAt) {
    this.lastMessageAt = sentAt;
    markRead(senderAvatarId, messageId);
  }

  public Long partnerOf(Long avatarId) {
    return isLowSide(avatarId) ? avatarHighId : avatarLowId;
  }

  public long visibleFromId(Long avatarId) {
    return isLowSide(avatarId) ? lowVisibleFromId : highVisibleFromId;
  }

  public long partnerLastReadId(Long avatarId) {
    return isLowSide(avatarId) ? highLastReadId : lowLastReadId;
  }

  // 방을 나간다: 이후로는 이 시점 이후의 메시지만 보인다
  public void leave(Long avatarId, long lastMessageId) {
    if (isLowSide(avatarId)) {
      lowLeft = true;
      lowVisibleFromId = lastMessageId;
      lowLastReadId = Math.max(lowLastReadId, lastMessageId);
    } else {
      highLeft = true;
      highVisibleFromId = lastMessageId;
      highLastReadId = Math.max(highLastReadId, lastMessageId);
    }
  }

}