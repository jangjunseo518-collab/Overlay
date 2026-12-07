package com.overlay.overlay.dm.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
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