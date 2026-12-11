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

  @Column(name = "quote_author_name", length = 100)
  private String quoteAuthorName;

  @Column(name = "quote_content", length = 500)
  private String quoteContent;

  @Column(name = "quote_post_content", length = 1000)
  private String quotePostContent;

  @Column(name = "quote_kind", length = 10)
  private String quoteKind;   // "COMMENT" 또는 "POST" (NULL이면 댓글)

  public static DmMessage create(Long conversationId, Long senderAvatarId, String content) {
    DmMessage m = new DmMessage();
    m.conversationId = conversationId;
    m.senderAvatarId = senderAvatarId;
    m.content = content;
    m.createdAt = LocalDateTime.now();
    return m;
  }

  public static DmMessage create(Long conversationId, Long senderAvatarId, String content,
      String quoteAuthorName, String quoteContent, String quotePostContent) {
    DmMessage m = create(conversationId, senderAvatarId, content);
    m.quoteAuthorName = quoteAuthorName;
    m.quoteContent = quoteContent;
    m.quotePostContent = quotePostContent;
    return m;
  }

  public static DmMessage create(Long conversationId, Long senderAvatarId, String content,
      String quoteAuthorName, String quoteContent, String quotePostContent, String quoteKind) {
    DmMessage m = create(conversationId, senderAvatarId, content,
        quoteAuthorName, quoteContent, quotePostContent);
    m.quoteKind = quoteKind;
    return m;
  }

  public boolean isPostQuote() {
    return "POST".equals(quoteKind);
  }

  public boolean hasQuote() {
    return quoteContent != null;
  }

}