package com.overlay.overlay.dm.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.dto.response.DmConversationResponse;
import com.overlay.overlay.dm.entity.DmConversation;
import com.overlay.overlay.dm.entity.DmMessage;
import com.overlay.overlay.dm.repository.DmConversationRepository;
import com.overlay.overlay.dm.repository.DmMessageRepository;
import com.overlay.overlay.dm.service.DmService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
  private static final String UNKNOWN_PARTNER_NAME = "알 수 없음";
  private static final int PREVIEW_LENGTH = 100;

  // 프로필 등에서 상대 캐릭터를 지정해 보내기 (방이 없으면 이때 생성)
  @Override
  @Transactional
  public DmMessage sendToAvatar(Long userId, Long targetAvatarId, String content) {
    Avatar sender = getActiveAvatar(userId);
    String text = validateContent(content);

    if (sender.getId().equals(targetAvatarId)) {
      throw new CustomException(ErrorCode.DM_CANNOT_SEND_SELF);
    }
    if (!avatarRepository.existsById(targetAvatarId)) {
      throw new CustomException(ErrorCode.AVATAR_NOT_FOUND);
    }

    DmConversation conversation = findOrCreateConversation(sender.getId(), targetAvatarId);
    return saveMessage(sender.getId(), conversation, text);
  }

  // 대화창에서 이미 있는 방으로 보내기
  @Override
  @Transactional
  public DmMessage sendToConversation(Long userId, Long conversationId, String content) {
    Avatar sender = getActiveAvatar(userId);
    String text = validateContent(content);

    DmConversation conversation = conversationRepository.findById(conversationId)
        .orElseThrow(() -> new CustomException(ErrorCode.DM_CONVERSATION_NOT_FOUND));

    if (!conversation.isParticipant(sender.getId())) {
      throw new CustomException(ErrorCode.DM_FORBIDDEN);
    }
    return saveMessage(sender.getId(), conversation, text);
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

  private DmMessage saveMessage(Long senderId, DmConversation conversation, String text) {
    if (conversation.isPartnerLeft(senderId)) {
      throw new CustomException(ErrorCode.DM_PARTNER_LEFT);
    }
    if (conversation.hasLeft(senderId)) {
      conversation.reopen(senderId);   // 나갔던 쪽이 다시 보내면 방을 되살린다
    }

    DmMessage message = messageRepository.save(
        DmMessage.create(conversation.getId(), senderId, text));
    conversation.onMessageSent(senderId, message.getId(), message.getCreatedAt());

    log.info("[DM] 메시지 전송: conversationId={}, senderAvatarId={}", conversation.getId(), senderId);
    return message;
  }
}