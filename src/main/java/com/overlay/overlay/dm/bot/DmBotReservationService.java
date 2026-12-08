package com.overlay.overlay.dm.bot;

import com.overlay.overlay.dm.entity.DmConversation;
import com.overlay.overlay.dm.entity.DmMessage;
import com.overlay.overlay.dm.repository.DmBotStateRepository;
import com.overlay.overlay.dm.repository.DmMessageRepository;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

// 사용자가 봇에게 DM을 보냈을 때: 연속 전송 제한 확인과 답장 예약
@Service
@RequiredArgsConstructor
public class DmBotReservationService {

  static final int MAX_PENDING_USER_MESSAGES = 10;
  @Value("${dm.bot.reply-delay-min-seconds:5}")
  private int minDelaySeconds;

  @Value("${dm.bot.reply-delay-max-seconds:10}")
  private int maxDelaySeconds;

  private final BotPersonaProvider botPersonaProvider;
  private final DmMessageRepository messageRepository;
  private final DmBotStateRepository botStateRepository;

  // 저장 전에 호출: 봇이 아직 답하지 않은 내 메시지가 한도에 도달했으면 거절한다
  public void checkPendingLimit(DmConversation conversation, Long senderId) {
    Long partnerId = conversation.partnerOf(senderId);
    if (!botPersonaProvider.isBot(partnerId)) {
      return;
    }

    long lastBotMessageId = messageRepository
        .findTopByConversationIdAndSenderAvatarIdOrderByIdDesc(conversation.getId(), partnerId)
        .map(DmMessage::getId)
        .orElse(0L);
    // 나가기 전 메시지는 봇이 읽지 않으니, 둘 중 더 나중 기준으로 센다
    long countAfterId = Math.max(lastBotMessageId, conversation.visibleFromId(senderId));
    long pending = messageRepository.countByConversationIdAndSenderAvatarIdAndIdGreaterThan(
        conversation.getId(), senderId, countAfterId);

    if (pending >= MAX_PENDING_USER_MESSAGES) {
      throw new CustomException(ErrorCode.DM_BOT_PENDING_LIMIT);
    }
  }

  // 저장 후에 호출: 상대가 봇이면 답장을 예약한다 (이미 예약이 있으면 그대로 둔다)
  public void reserveReply(DmConversation conversation, Long senderId) {
    Long partnerId = conversation.partnerOf(senderId);
    if (!botPersonaProvider.isBot(partnerId)) {
      return;
    }

    LocalDateTime now = LocalDateTime.now();
    int min = Math.max(1, minDelaySeconds);
    int max = Math.max(min, maxDelaySeconds);
    long delay = ThreadLocalRandom.current().nextLong(min, max + 1L);

    botStateRepository.insertIfAbsent(conversation.getId(), partnerId, now);
    botStateRepository.scheduleIfNone(conversation.getId(), now.plusSeconds(delay), now);
  }
}