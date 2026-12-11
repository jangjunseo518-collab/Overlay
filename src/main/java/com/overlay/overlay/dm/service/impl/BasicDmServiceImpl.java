package com.overlay.overlay.dm.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.dm.bot.DmBotReservationService;
import com.overlay.overlay.dm.dto.response.DmConversationResponse;
import com.overlay.overlay.dm.dto.response.DmMessageResponse;
import com.overlay.overlay.dm.dto.response.DmConversationDetailResponse;
import com.overlay.overlay.dm.dto.response.DmQuoteResponse;
import com.overlay.overlay.dm.entity.DmBotState;
import com.overlay.overlay.dm.entity.DmConversation;
import com.overlay.overlay.dm.entity.DmMessage;
import com.overlay.overlay.dm.repository.DmBotStateRepository;
import com.overlay.overlay.dm.repository.DmConversationRepository;
import com.overlay.overlay.dm.repository.DmMessageRepository;
import com.overlay.overlay.dm.service.DmService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.repository.PostRepository;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicDmServiceImpl implements DmService {

  private static final int MAX_CONTENT_LENGTH = 1000;

  private final UserRepository userRepository;
  private final AvatarRepository avatarRepository;
  private final DmConversationRepository conversationRepository;
  private final DmMessageRepository messageRepository;
  private final DmBotReservationService botReservationService;
  private final DmBotStateRepository botStateRepository;
  private final AffinityService affinityService;
  private final CommentRepository commentRepository;
  private final PostRepository postRepository;

  private static final int PREVIEW_LENGTH = 100;
  private static final int MAX_PAGE_SIZE = 100;
  private static final String UNKNOWN_PARTNER_NAME = "알 수 없음";


  // 프로필 등에서 상대 캐릭터를 지정해 보내기 (방이 없으면 이때 생성)
  @Override
  @Transactional
  public DmMessageResponse sendToAvatar(
      Long userId, Long targetAvatarId, String content,
      Long quoteCommentId, Long quotePostId) {

    Avatar sender = getActiveAvatar(userId);
    String text = validateContent(content);

    if (sender.getId().equals(targetAvatarId)) {
      throw new CustomException(ErrorCode.DM_CANNOT_SEND_SELF);
    }
    if (!avatarRepository.existsById(targetAvatarId)) {
      throw new CustomException(ErrorCode.AVATAR_NOT_FOUND);
    }

    QuoteSnapshot quote = resolveQuote(
        quoteCommentId, quotePostId, targetAvatarId);    DmConversation conversation = findOrCreateConversation(sender.getId(), targetAvatarId);
    return saveMessage(sender.getId(), conversation, text, quote);
  }

  @Override
  @Transactional
  public DmMessageResponse sendToConversation(
      Long userId, Long conversationId, String content,
      Long quoteCommentId, Long quotePostId) {

    Avatar sender = getActiveAvatar(userId);
    String text = validateContent(content);

    DmConversation conversation = conversationRepository.findById(conversationId)
        .orElseThrow(() -> new CustomException(ErrorCode.DM_CONVERSATION_NOT_FOUND));

    if (!conversation.isParticipant(sender.getId())) {
      throw new CustomException(ErrorCode.DM_FORBIDDEN);
    }
    QuoteSnapshot quote =
        resolveQuote(quoteCommentId, quotePostId,
            conversation.partnerOf(sender.getId()));
    return saveMessage(sender.getId(), conversation, text, quote);
  }

  @Override
  @Transactional(readOnly = true)
  public List<DmConversationResponse> getMyConversations(Long userId) {
    Avatar me = getActiveAvatar(userId);
    Long meId = me.getId();

    List<DmConversation> conversations = conversationRepository.findVisibleByAvatar(meId);
    if (conversations.isEmpty()) {
      return List.of();
    }

    List<Long> conversationIds = conversations.stream().map(DmConversation::getId).toList();

    // 상대 캐릭터, 마지막 메시지, 안읽음 개수를 각각 한 번에 조회
    Set<Long> partnerIds = conversations.stream()
        .map(c -> c.partnerOf(meId))
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
    Map<Long, Avatar> partners = avatarRepository.findAllById(partnerIds).stream()
        .collect(Collectors.toMap(Avatar::getId, a -> a));

    Map<Long, DmMessage> latest = messageRepository.findLatestByConversationIds(conversationIds).stream()
        .collect(Collectors.toMap(DmMessage::getConversationId, m -> m));

    Map<Long, Long> unread = new HashMap<>();
    for (Object[] row : messageRepository.countUnreadByConversation(conversationIds, meId)) {
      unread.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
    }

    return conversations.stream().map(c -> {
      Long partnerId = c.partnerOf(meId);
      Avatar partner = partnerId == null ? null : partners.get(partnerId);
      DmMessage last = latest.get(c.getId());

      return new DmConversationResponse(
          c.getId(),
          partner == null ? null : partner.getId(),
          partner == null ? UNKNOWN_PARTNER_NAME : partner.getName(),
          partner == null ? null : partner.getProfileImageUrl(),
          c.isPartnerLeft(meId),
          last == null ? null : preview(last.getContent()),
          last != null && meId.equals(last.getSenderAvatarId()),
          c.getLastMessageAt(),
          unread.getOrDefault(c.getId(), 0L)
      );
    }).toList();
  }

  @Override
  @Transactional
  public DmConversationDetailResponse getMessages(Long userId, Long conversationId,
      Long afterId, Long beforeId, int size) {
    return getMessages(userId, conversationId, afterId, beforeId, size, true);
  }

  @Override
  @Transactional   // 읽음 위치를 갱신하므로 readOnly가 아니다
  public DmConversationDetailResponse getMessages(Long userId, Long conversationId,
      Long afterId, Long beforeId, int size, boolean markRead) {
    Avatar me = getActiveAvatar(userId);
    Long meId = me.getId();
    DmConversation conversation = getVisibleConversation(meId, conversationId);

    int limit = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
    long visibleFrom = conversation.visibleFromId(meId);

    List<DmMessage> messages;
    boolean hasMoreOlder = false;

    if (afterId != null) {
      // 폴링: 새 메시지만
      messages = messageRepository.findByConversationIdAndIdGreaterThanOrderByIdAsc(
          conversationId, Math.max(afterId, visibleFrom), PageRequest.of(0, limit));
    } else {
      // 처음 열기 또는 위로 스크롤: 하나 더 가져와서 더 있는지 판단
      List<DmMessage> desc = beforeId != null
          ? messageRepository.findByConversationIdAndIdGreaterThanAndIdLessThanOrderByIdDesc(
          conversationId, visibleFrom, beforeId, PageRequest.of(0, limit + 1))
          : messageRepository.findByConversationIdAndIdGreaterThanOrderByIdDesc(
              conversationId, visibleFrom, PageRequest.of(0, limit + 1));

      hasMoreOlder = desc.size() > limit;
      if (hasMoreOlder) {
        desc = desc.subList(0, limit);
      }
      messages = new ArrayList<>(desc);
      Collections.reverse(messages);   // 화면에는 오래된 순으로
    }

    // 읽음 처리: markRead가 true일 때만. afterId까지는 클라이언트가 이미 본 것으로 본다
    if (markRead) {
      long seenUpTo = messages.stream().mapToLong(DmMessage::getId).max().orElse(0L);
      if (afterId != null) {
        long latestId = messageRepository
            .findTopByConversationIdOrderByIdDesc(conversationId)
            .map(DmMessage::getId).orElse(0L);
        seenUpTo = Math.max(seenUpTo, Math.min(afterId, latestId));   // 없는 ID까지 읽음 처리되지 않게
      }
      if (seenUpTo > 0) {
        conversation.markRead(meId, seenUpTo);   // 더 큰 값일 때만 바뀐다
      }
    }

    Long partnerId = conversation.partnerOf(meId);
    Avatar partner = partnerId == null ? null : avatarRepository.findById(partnerId).orElse(null);

    List<DmMessageResponse> items = messages.stream()
        .map(m -> toMessageResponse(m, meId))
        .toList();

    // 봇 방이면 봇이 자리를 비운 상태인지 (프론트가 입력을 잠그는 데 쓴다)
    LocalDateTime now = LocalDateTime.now();
    DmBotState botState = botStateRepository.findById(conversationId).orElse(null);
    long awaySeconds = botState == null ? 0L : botState.awayRemainingSeconds(now);
    String awayReason = awaySeconds > 0 && botState.getAwayReason() != null
        ? botState.getAwayReason().name() : null;

    return new DmConversationDetailResponse(
        conversation.getId(),
        partner == null ? null : partner.getId(),
        partner == null ? UNKNOWN_PARTNER_NAME : partner.getName(),
        partner == null ? null : partner.getProfileImageUrl(),
        conversation.isPartnerLeft(meId),
        conversation.partnerLastReadId(meId),
        hasMoreOlder,
        items,
        awaySeconds,
        awayReason
    );
  }

  @Override
  @Transactional
  public void leaveConversation(Long userId, Long conversationId) {
    Avatar me = getActiveAvatar(userId);
    Long meId = me.getId();
    DmConversation conversation = getVisibleConversation(meId, conversationId);

    // 상대가 이미 없으면 방 전체를 삭제 (메시지는 DB의 CASCADE로 함께 삭제)
    if (conversation.isPartnerLeft(meId)) {
      conversationRepository.delete(conversation);
      log.info("[DM] 방 삭제: conversationId={}, avatarId={}", conversationId, meId);
      return;
    }

    long lastMessageId = messageRepository.findTopByConversationIdOrderByIdDesc(conversationId)
        .map(DmMessage::getId)
        .orElse(0L);
    conversation.leave(meId, lastMessageId);

    log.info("[DM] 방 나가기: conversationId={}, avatarId={}", conversationId, meId);
  }

  @Override
  @Transactional(readOnly = true)
  public long getUnreadCount(Long userId) {
    Avatar me = getActiveAvatar(userId);
    return messageRepository.countUnreadTotal(me.getId());
  }

  @Override
  @Transactional(readOnly = true)
  public Long findConversationIdWith(Long userId, Long targetAvatarId) {
    Avatar me = getActiveAvatar(userId);
    Long meId = me.getId();
    if (meId.equals(targetAvatarId)) {
      return null;
    }

    Long lowId = Math.min(meId, targetAvatarId);
    Long highId = Math.max(meId, targetAvatarId);

    return conversationRepository.findByAvatarLowIdAndAvatarHighId(lowId, highId)
        .filter(c -> !c.hasLeft(meId))     // 내가 나간 방은 보이지 않는다
        .map(DmConversation::getId)
        .orElse(null);
  }

  // 내가 참여 중이고 나가지 않은 방만 볼 수 있다
  private DmConversation getVisibleConversation(Long avatarId, Long conversationId) {
    DmConversation conversation = conversationRepository.findById(conversationId)
        .orElseThrow(() -> new CustomException(ErrorCode.DM_CONVERSATION_NOT_FOUND));
    if (!conversation.isParticipant(avatarId)) {
      throw new CustomException(ErrorCode.DM_FORBIDDEN);
    }
    if (conversation.hasLeft(avatarId)) {
      throw new CustomException(ErrorCode.DM_CONVERSATION_NOT_FOUND);
    }
    return conversation;
  }

  private String preview(String content) {
    return content.length() <= PREVIEW_LENGTH ? content : content.substring(0, PREVIEW_LENGTH) + "...";
  }

  private Avatar getActiveAvatar(Long userId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }
    return avatar;
  }

  private String validateContent(String content) {
    String text = content == null ? "" : content.strip();
    if (text.isEmpty()) {
      throw new CustomException(ErrorCode.DM_CONTENT_EMPTY);
    }
    if (text.length() > MAX_CONTENT_LENGTH) {
      throw new CustomException(ErrorCode.DM_CONTENT_TOO_LONG);
    }
    return text;
  }

  private DmConversation findOrCreateConversation(Long avatarAId, Long avatarBId) {
    Long lowId = Math.min(avatarAId, avatarBId);
    Long highId = Math.max(avatarAId, avatarBId);

    return conversationRepository.findByAvatarLowIdAndAvatarHighId(lowId, highId)
        .orElseGet(() -> {
          conversationRepository.insertIfAbsent(lowId, highId, LocalDateTime.now());
          return conversationRepository.findByAvatarLowIdAndAvatarHighId(lowId, highId)
              .orElseThrow(() -> new CustomException(ErrorCode.INTERNAL_SERVER_ERROR));
        });
  }

  private DmMessageResponse saveMessage(
      Long senderId, DmConversation conversation, String text, QuoteSnapshot quote) {
    if (conversation.isPartnerLeft(senderId)) {
      throw new CustomException(ErrorCode.DM_PARTNER_LEFT);
    }

    botReservationService.checkPendingLimit(conversation, senderId);

    if (conversation.hasLeft(senderId)) {
      conversation.reopen(senderId);
    }

    DmMessage entity = quote == null
        ? DmMessage.create(conversation.getId(), senderId, text)
        : DmMessage.create(conversation.getId(), senderId, text,
            quote.authorName(), quote.content(), quote.postContent(), quote.kind());
    DmMessage message = messageRepository.save(entity);
    conversation.onMessageSent(senderId, message.getId(), message.getCreatedAt());
    botReservationService.reserveReply(conversation, senderId);
    affinityService.recordDm(senderId, conversation.partnerOf(senderId));

    log.info("[DM] 메시지 전송: conversationId={}, senderAvatarId={}", conversation.getId(), senderId);
    return toMessageResponse(message, senderId);
  }

  private DmMessageResponse toMessageResponse(DmMessage m, Long meId) {
    return new DmMessageResponse(
        m.getId(),
        m.getConversationId(),
        m.getSenderAvatarId(),
        meId.equals(m.getSenderAvatarId()),
        m.getContent(),
        m.getCreatedAt(),
        m.hasQuote()
            ? new DmQuoteResponse(m.getQuoteAuthorName(), m.getQuoteContent(),
            m.isPostQuote() ? "POST" : "COMMENT")
            : null);  }

  private static final int QUOTE_COMMENT_MAX = 500;
  private static final int QUOTE_POST_MAX = 300;

  private record QuoteSnapshot(String authorName, String content, String postContent, String kind) {}

  // 인용은 DM 상대가 쓴 댓글 또는 피드만 허용하고, 그 시점의 내용을 복사해 둔다
  private QuoteSnapshot resolveQuote(Long quoteCommentId, Long quotePostId, Long partnerAvatarId) {
    if (quoteCommentId == null && quotePostId == null) {
      return null;
    }
    if (quoteCommentId != null && quotePostId != null) {
      throw new CustomException(ErrorCode.DM_QUOTE_INVALID);
    }

    if (quotePostId != null) {
      Post post = postRepository.findById(quotePostId)
          .orElseThrow(() -> new CustomException(ErrorCode.DM_QUOTE_INVALID));
      if (partnerAvatarId == null || !partnerAvatarId.equals(post.getAvatar().getId())) {
        throw new CustomException(ErrorCode.DM_QUOTE_INVALID);
      }
      return new QuoteSnapshot(
          clip(post.getAvatar().getName(), 100),
          clip(post.getContent(), QUOTE_COMMENT_MAX),
          null,
          "POST");
    }

    Comment comment = commentRepository.findById(quoteCommentId)
        .orElseThrow(() -> new CustomException(ErrorCode.DM_QUOTE_INVALID));
    if (partnerAvatarId == null || !partnerAvatarId.equals(comment.getAvatar().getId())) {
      throw new CustomException(ErrorCode.DM_QUOTE_INVALID);
    }
    return new QuoteSnapshot(
        clip(comment.getAvatar().getName(), 100),
        clip(comment.getContent(), QUOTE_COMMENT_MAX),
        clip(comment.getPost().getContent(), QUOTE_POST_MAX),
        "COMMENT");
  }

  private static String clip(String text, int max) {
    String clean = text == null ? "" : text.strip();
    return clean.length() > max ? clean.substring(0, max) : clean;
  }

}