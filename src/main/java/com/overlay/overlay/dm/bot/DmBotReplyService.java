package com.overlay.overlay.dm.bot;

import com.overlay.overlay.avatar.entity.AffinityLevel;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.BotNote;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotNoteRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.dm.entity.DmBotAwayReason;
import com.overlay.overlay.dm.entity.DmBotState;
import com.overlay.overlay.dm.entity.DmConversation;
import com.overlay.overlay.dm.entity.DmMessage;
import com.overlay.overlay.dm.repository.DmBotStateRepository;
import com.overlay.overlay.dm.repository.DmConversationRepository;
import com.overlay.overlay.dm.repository.DmMessageRepository;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.global.ai.BotPersonaTexts;
import com.overlay.overlay.global.ai.BotWorldLore;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// 답장 시각이 된 봇 DM 방에 답장을 보낸다.
// Gemini 호출(최대 30초) 동안 DB 트랜잭션을 잡고 있지 않도록 단계별로 트랜잭션을 나눈다.
@Slf4j
@Service
@RequiredArgsConstructor
public class DmBotReplyService {

  static final int WINDOW_MINUTES = 10;
  static final int MIN_WINDOW_LIMIT = 10;
  static final int MAX_WINDOW_LIMIT = 20;
  static final int COOLDOWN_JITTER_MIN_SECONDS = 5;
  static final int COOLDOWN_JITTER_MAX_SECONDS = 30;
  static final int DEFER_MIN_SECONDS = 10;
  static final int DEFER_MAX_SECONDS = 25;

  static final int ERROR_AWAY_MIN_SECONDS = 120;   // 연속 실패 뒤 자리 비움 (2~3분)
  static final int ERROR_AWAY_MAX_SECONDS = 180;
  private static final int BATCH_SIZE = 5;
  private static final int HISTORY_SIZE = 20;
  private static final int MAX_REPLY_LENGTH = 1000;
  static final int MAX_ATTEMPTS = 3;                              // 처음 시도 + 재시도 2회
  static final int[] RETRY_DELAY_SECONDS = {20, 40};              // 1번째, 2번째 실패 뒤 대기
  private static final String UNKNOWN_PARTNER_NAME = "상대";

  private final DmBotStateRepository botStateRepository;
  private final DmConversationRepository conversationRepository;
  private final DmMessageRepository messageRepository;
  private final AvatarRepository avatarRepository;
  private final BotNoteRepository botNoteRepository;
  private final AffinityService affinityService;
  private final BotPersonaProvider botPersonaProvider;
  private final DmBotQuotaService quotaService;
  private final TransactionTemplate tx;

  // away가 true면 Gemini 없이 자리 비움 메시지를 보낸다. userId는 상대 계정(한도 계산용).
  // awayPlan은 그 메시지를 보낸 뒤 입력을 잠글 시각과 이유 (구간이 이미 끝났으면 null)
  private record Prepared(String prompt, boolean away, Long userId, AwayPlan awayPlan) {
  }

  // 자리 비움 메시지를 보낼 때 함께 기록하는 "언제까지, 왜"
  private record AwayPlan(LocalDateTime until, DmBotAwayReason reason) {
  }

  // 답장 시각이 된 방들을 처리한다 (스케줄러가 몇 초마다 호출)
  public void processDueReplies() {
    LocalDateTime now = LocalDateTime.now();
    List<DmBotState> due = botStateRepository
        .findByReplyDueAtLessThanEqualOrderByReplyDueAtAsc(now, PageRequest.of(0, BATCH_SIZE));

    for (DmBotState state : due) {
      Long conversationId = state.getConversationId();
      Long botId = state.getBotAvatarId();

      // 예약을 먼저 가져간다. 이미 다른 곳에서 가져갔으면 건너뛴다
      Integer claimed = tx.execute(s -> botStateRepository.claimDueReply(conversationId, now));
      if (claimed == null || claimed == 0) {
        continue;
      }

      try {
        reply(conversationId, botId);
      } catch (Exception e) {
        log.error("[DM봇] 답장 실패: conversationId={}, botAvatarId={}", conversationId, botId, e);
        handleFailure(conversationId, botId);
      }
    }
  }

  private void reply(Long conversationId, Long botId) {
    // 1) 짧은 트랜잭션: 구간 확인, 읽음 처리, 프롬프트 준비
    Prepared prepared = tx.execute(s -> prepare(conversationId, botId));
    if (prepared == null) {
      return;   // 답할 메시지가 없거나, 방이 없어졌거나, 쿨다운 중이다
    }

    // 2) 트랜잭션 밖: 한도를 확인하고 Gemini 호출 (구간의 마지막 답장은 호출 없이 템플릿)
    String text;
    AwayPlan awayPlan;
    if (prepared.away()) {
      text = DmBotAwayMessages.random(botId);
      awayPlan = prepared.awayPlan();
    } else {
      DmBotQuotaService.Result quota = quotaService.tryAcquire(botId, prepared.userId());
      if (quota == DmBotQuotaService.Result.MINUTE_LIMIT) {
        deferReply(conversationId);   // 잠시 뒤에 다시 시도한다 (답장으로 세지 않는다)
        return;
      }
      if (quota == DmBotQuotaService.Result.OK) {
        text = clean(botPersonaProvider.generate(botId, prepared.prompt()));
        awayPlan = null;
      } else {
        // 일일 한도를 다 썼으면 템플릿으로 대체하고, 한도가 풀리는 시각까지 입력을 잠근다
        ZonedDateTime reset = DmBotResetTime.nextReset(Instant.now());
        text = DmBotAwayMessages.limitMessage(botId, DmBotResetTime.displayText(reset));
        awayPlan = new AwayPlan(DmBotResetTime.toServerLocal(reset), DmBotAwayReason.LIMIT);
      }
    }

    // 3) 짧은 트랜잭션: 답장 저장
    tx.executeWithoutResult(s -> saveReply(conversationId, botId, text, awayPlan));
  }

  private Prepared prepare(Long conversationId, Long botId) {
    DmConversation conversation = conversationRepository.findById(conversationId).orElse(null);
    DmBotState state = botStateRepository.findById(conversationId).orElse(null);
    if (conversation == null || state == null || conversation.isPartnerLeft(botId)) {
      return null;   // 방이 없거나 상대가 나갔다
    }
    Long humanId = conversation.partnerOf(botId);
    Avatar human = avatarRepository.findById(humanId).orElse(null);
    if (human == null) {
      return null;
    }

    long lastBotMessageId = messageRepository
        .findTopByConversationIdAndSenderAvatarIdOrderByIdDesc(conversationId, botId)
        .map(DmMessage::getId)
        .orElse(0L);

    // 상대가 볼 수 있는 범위의 최근 대화 (오래된 순)
    List<DmMessage> history = new ArrayList<>(messageRepository
        .findByConversationIdAndIdGreaterThanOrderByIdDesc(
            conversationId, conversation.visibleFromId(humanId), PageRequest.of(0, HISTORY_SIZE)));
    Collections.reverse(history);

    long lastHumanMessageId = history.stream()
        .filter(m -> m.getId() > lastBotMessageId)
        .mapToLong(DmMessage::getId)
        .max()
        .orElse(0L);
    if (lastHumanMessageId == 0L) {
      return null;   // 이미 답했다
    }

    // 자리를 비운 상태면(API로 직접 보낸 메시지 등) 끝난 뒤로 미룬다. 끝났으면 상태를 지운다
    LocalDateTime now = LocalDateTime.now();
    if (state.isAway(now)) {
      state.rescheduleReply(state.getAwayUntil().plusSeconds(randomCooldownJitter()));
      log.info("[DM봇] 자리 비움 중, 미룸: conversationId={}, 이유={}, 다음 시도={}",
          conversationId, state.getAwayReason(), state.getReplyDueAt());
      return null;
    }
    if (state.getAwayUntil() != null) {
      state.clearAway();
    }

    // 10분 구간: 없거나 끝났으면 새로 시작하고, 한도를 다 썼으면 구간이 끝날 때까지 쉰다
    if (!state.isWindowOpen(now, WINDOW_MINUTES)) {
      state.startWindow(now, randomWindowLimit());
    }
    if (state.isWindowFull()) {
      state.rescheduleReply(state.windowEndsAt(WINDOW_MINUTES).plusSeconds(randomCooldownJitter()));
      log.info("[DM봇] 구간 한도 도달, 쿨다운: conversationId={}, 다음 시도={}",
          conversationId, state.getReplyDueAt());
      return null;
    }

    // 봇이 메시지를 읽었다고 표시 (사용자 화면에 "읽음"이 뜬다)
    conversation.markRead(botId, lastHumanMessageId);

    Long userId = human.getUser().getId();
    if (state.isNextReplyTheLast()) {
      // 구간의 마지막 답장: 구간이 끝날 때까지 입력을 잠근다
      LocalDateTime windowEnd = state.windowEndsAt(WINDOW_MINUTES);
      AwayPlan plan = windowEnd != null && windowEnd.isAfter(now)
          ? new AwayPlan(windowEnd, DmBotAwayReason.COOLDOWN) : null;
      return new Prepared(null, true, userId, plan);
    }

    String partnerNote = botNoteRepository.findByAvatarIdAndBotAvatarId(humanId, botId)
        .map(BotNote::getNote)
        .orElse(null);
    AffinityLevel level = affinityService.getLevel(humanId, botId);

    String prompt = DmBotPromptBuilder.build(
        BotPersonaTexts.getCharacterDescription(botId),
        BotWorldLore.forDm(botId),
        human.getName() != null ? human.getName() : UNKNOWN_PARTNER_NAME,
        human.getBio(), partnerNote, level,
        botId, history, lastBotMessageId);
    return new Prepared(prompt, false, userId, null);
  }

  // awayPlan이 있으면 답장을 저장하면서 자리 비움 상태도 함께 기록한다
  private void saveReply(Long conversationId, Long botId, String text, AwayPlan awayPlan) {
    DmConversation conversation = conversationRepository.findById(conversationId).orElse(null);
    if (conversation == null || conversation.isPartnerLeft(botId)) {
      return;   // 생성하는 동안 상대가 나갔다
    }

    DmMessage message = messageRepository.save(DmMessage.create(conversationId, botId, text));
    conversation.onMessageSent(botId, message.getId(), message.getCreatedAt());
    botStateRepository.findById(conversationId).ifPresent(state -> {
      state.recordReply();
      if (awayPlan != null) {
        state.startAway(awayPlan.until(), awayPlan.reason());
      }
    });

    log.info("[DM봇] 답장 전송: conversationId={}, botAvatarId={}", conversationId, botId);
  }

  // 분당 한도에 걸렸으면 잠시 뒤로 미룬다
  private void deferReply(Long conversationId) {
    int delay = ThreadLocalRandom.current().nextInt(DEFER_MIN_SECONDS, DEFER_MAX_SECONDS + 1);
    tx.executeWithoutResult(s -> botStateRepository.findById(conversationId)
        .ifPresent(state -> state.rescheduleReply(LocalDateTime.now().plusSeconds(delay))));
    log.info("[DM봇] 분당 한도, {}초 뒤로 미룸: conversationId={}", delay, conversationId);
  }

  // 생성 결과가 비었으면 실패로 보고, 너무 길면 DB 제한에 맞게 자른다
  private String clean(String generated) {
    String text = generated == null ? "" : generated.strip();
    if (text.isEmpty()) {
      throw new IllegalStateException("봇 답장이 비어 있습니다.");
    }
    return text.length() > MAX_REPLY_LENGTH ? text.substring(0, MAX_REPLY_LENGTH) : text;
  }

  private static int randomWindowLimit() {
    return ThreadLocalRandom.current().nextInt(MIN_WINDOW_LIMIT, MAX_WINDOW_LIMIT + 1);
  }

  private static int randomCooldownJitter() {
    return ThreadLocalRandom.current()
        .nextInt(COOLDOWN_JITTER_MIN_SECONDS, COOLDOWN_JITTER_MAX_SECONDS + 1);
  }

  // 실패를 기록한다: 횟수가 남았으면 잠시 뒤 재시도, 다 썼으면 자리 비움 메시지로 답한다
  private void handleFailure(Long conversationId, Long botId) {
    try {
      tx.executeWithoutResult(s -> {
        DmBotState state = botStateRepository.findById(conversationId).orElse(null);
        if (state == null) {
          return;
        }

        int attempts = state.recordFailure();
        if (attempts >= MAX_ATTEMPTS) {
          log.warn("[DM봇] 재시도 {}회 모두 실패, 자리 비움 메시지로 대체: conversationId={}",
              attempts, conversationId);
          int awaySeconds = ThreadLocalRandom.current()
              .nextInt(ERROR_AWAY_MIN_SECONDS, ERROR_AWAY_MAX_SECONDS + 1);
          AwayPlan plan = new AwayPlan(
              LocalDateTime.now().plusSeconds(awaySeconds), DmBotAwayReason.ERROR);
          // 저장하면 실패 횟수도 초기화된다
          saveReply(conversationId, botId, DmBotAwayMessages.random(botId), plan);
        } else {
          state.rescheduleReply(
              LocalDateTime.now().plusSeconds(RETRY_DELAY_SECONDS[attempts - 1]));
        }
      });
    } catch (Exception e) {
      log.error("[DM봇] 실패 처리도 실패: conversationId={}", conversationId, e);
    }
  }
}