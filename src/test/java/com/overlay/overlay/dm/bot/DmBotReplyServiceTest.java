package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.entity.DmBotAwayReason;
import com.overlay.overlay.dm.entity.DmBotState;
import com.overlay.overlay.dm.entity.DmConversation;
import com.overlay.overlay.dm.entity.DmMessage;

import com.overlay.overlay.dm.repository.DmBotStateRepository;
import com.overlay.overlay.dm.repository.DmConversationRepository;
import com.overlay.overlay.dm.repository.DmMessageRepository;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@TestPropertySource(properties = "dm.bot.key-minute-limit=1000")
class DmBotReplyServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT_ID = 1000L;   // 마이그레이션으로 시드된 봇 캐릭터(다온)

  @Autowired DmBotReplyService replyService;
  @Autowired DmBotStateRepository botStateRepository;
  @Autowired DmConversationRepository conversationRepository;
  @Autowired DmMessageRepository messageRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  @PersistenceContext EntityManager em;

  @MockitoBean BotPersonaProvider botPersonaProvider;   // 실제 Gemini 호출을 막는다

  Avatar human;
  DmConversation conversation;

  @BeforeEach
  void setUp() {
    User owner = saveUser();
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(owner)
        .build());
    human = avatarRepository.save(Avatar.builder()
        .user(saveUser())
        .world(world)
        .name("여행자")
        .bio("소개")
        .build());
    conversation = conversationRepository.save(DmConversation.create(BOT_ID, human.getId()));
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("r" + n + "@test.com")
        .password("pw")
        .nickname("r" + n)
        .build());
  }

  private DmMessage humanSays(String content) {
    DmMessage m = messageRepository.save(
        DmMessage.create(conversation.getId(), human.getId(), content));
    conversation.onMessageSent(human.getId(), m.getId(), m.getCreatedAt());
    return m;
  }

  private void reserveReply(LocalDateTime dueAt) {
    DmBotState state = DmBotState.create(conversation.getId(), BOT_ID);
    state.scheduleReply(dueAt);
    botStateRepository.save(state);
    em.flush();
  }

  private List<DmMessage> latestMessages() {
    em.flush();
    em.clear();
    return messageRepository.findByConversationIdAndIdGreaterThanOrderByIdDesc(
        conversation.getId(), 0L, PageRequest.of(0, 20));   // 최근 순
  }

  // 이미 failures번 연속 실패한 상태로 예약한다
  private void reserveReplyAfterFailures(int failures) {
    DmBotState state = DmBotState.create(conversation.getId(), BOT_ID);
    state.scheduleReply(LocalDateTime.now().minusSeconds(1));
    for (int i = 0; i < failures; i++) {
      state.recordFailure();
    }
    botStateRepository.save(state);
    em.flush();
  }

  @Test
  void 쌓인_메시지에_한_번만_답장하고_읽음_처리한다() {
    humanSays("안녕");
    humanSays("오늘 뭐해?");
    humanSays("답장 줘");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("안녕하세요, 다온이에요.");

    replyService.processDueReplies();

    List<DmMessage> messages = latestMessages();
    assertThat(messages).hasSize(4);   // 사용자 3 + 봇 답장 1
    DmMessage reply = messages.get(0);
    assertThat(reply.getSenderAvatarId()).isEqualTo(BOT_ID);
    assertThat(reply.getContent()).isEqualTo("안녕하세요, 다온이에요.");
    verify(botPersonaProvider, times(1)).generate(eq(BOT_ID), anyString());

    DmConversation c = conversationRepository.findById(conversation.getId()).orElseThrow();
    assertThat(c.partnerLastReadId(human.getId())).isEqualTo(reply.getId());   // 봇이 읽음 처리
    assertThat(botStateRepository.findById(conversation.getId()).orElseThrow()
        .getReplyDueAt()).isNull();   // 예약이 비워졌다
  }

  @Test
  void 프롬프트에_쌓인_메시지가_모두_들어간다() {
    humanSays("안녕");
    humanSays("오늘 뭐해?");
    humanSays("답장 줘");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("네");

    replyService.processDueReplies();

    ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
    verify(botPersonaProvider).generate(eq(BOT_ID), prompt.capture());
    assertThat(prompt.getValue()).contains("안녕", "오늘 뭐해?", "답장 줘", "여행자");
  }

  @Test
  void 답장_시각이_아직_안_됐으면_아무것도_하지_않는다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().plusMinutes(1));

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages()).hasSize(1);
  }

  @Test
  void 이미_답한_뒤라_답할_메시지가_없으면_호출하지_않는다() {
    humanSays("안녕");
    messageRepository.save(DmMessage.create(conversation.getId(), BOT_ID, "이미 답했어요"));
    reserveReply(LocalDateTime.now().minusSeconds(1));

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages()).hasSize(2);
  }

  @Test
  void 상대가_방을_나갔으면_답하지_않고_예약만_비운다() {
    DmMessage last = humanSays("안녕");
    conversation.leave(human.getId(), last.getId());
    reserveReply(LocalDateTime.now().minusSeconds(1));

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages()).hasSize(1);
    assertThat(botStateRepository.findById(conversation.getId()).orElseThrow()
        .getReplyDueAt()).isNull();
  }

  @Test
  void 첫_실패는_답장_없이_20초_뒤로_다시_예약된다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString()))
        .thenThrow(new IllegalStateException("Gemini 오류"));

    replyService.processDueReplies();

    assertThat(latestMessages()).hasSize(1);   // 답장 없음
    DmBotState state = reloadState();
    assertThat(state.getReplyAttempts()).isEqualTo(1);
    assertThat(state.getReplyDueAt()).isAfter(LocalDateTime.now().plusSeconds(10));
    assertThat(state.getReplyDueAt()).isBefore(LocalDateTime.now().plusSeconds(25));
  }

  @Test
  void 두번째_실패는_40초_뒤로_다시_예약된다() {
    humanSays("안녕");
    reserveReplyAfterFailures(1);
    when(botPersonaProvider.generate(eq(BOT_ID), anyString()))
        .thenThrow(new IllegalStateException("Gemini 오류"));

    replyService.processDueReplies();

    assertThat(latestMessages()).hasSize(1);
    DmBotState state = reloadState();
    assertThat(state.getReplyAttempts()).isEqualTo(2);
    assertThat(state.getReplyDueAt()).isAfter(LocalDateTime.now().plusSeconds(30));
    assertThat(state.getReplyDueAt()).isBefore(LocalDateTime.now().plusSeconds(45));
  }

  @Test
  void 세번째_실패는_자리_비움_메시지로_답하고_횟수를_초기화한다() {
    humanSays("안녕");
    reserveReplyAfterFailures(2);
    when(botPersonaProvider.generate(eq(BOT_ID), anyString()))
        .thenThrow(new IllegalStateException("Gemini 오류"));

    replyService.processDueReplies();

    List<DmMessage> messages = latestMessages();
    assertThat(messages).hasSize(2);
    assertThat(messages.get(0).getSenderAvatarId()).isEqualTo(BOT_ID);
    assertThat(DmBotAwayMessages.forBot(BOT_ID)).contains(messages.get(0).getContent());
    DmBotState state = reloadState();
    assertThat(state.getReplyAttempts()).isZero();
    assertThat(state.getReplyDueAt()).isNull();
    assertThat(state.getWindowReplyCount()).isEqualTo(1);
  }

  @Test
  void 세번째_실패_뒤에는_2분에서_3분_동안_ERROR_상태로_잠근다() {
    humanSays("안녕");
    reserveReplyAfterFailures(2);
    when(botPersonaProvider.generate(eq(BOT_ID), anyString()))
        .thenThrow(new IllegalStateException("Gemini 오류"));

    replyService.processDueReplies();

    DmBotState state = reloadState();
    assertThat(state.getAwayReason()).isEqualTo(DmBotAwayReason.ERROR);
    assertThat(state.getAwayUntil()).isAfter(LocalDateTime.now().plusSeconds(110));
    assertThat(state.getAwayUntil()).isBefore(LocalDateTime.now().plusSeconds(185));
  }

  @Test
  void 구간의_마지막_답장은_구간이_끝날_때까지_COOLDOWN_상태로_잠근다() {
    humanSays("안녕");
    LocalDateTime windowStart = LocalDateTime.now();
    reserveReplyInWindow(LocalDateTime.now().minusSeconds(1), windowStart, 3, 2);

    replyService.processDueReplies();

    DmBotState state = reloadState();
    assertThat(state.getAwayReason()).isEqualTo(DmBotAwayReason.COOLDOWN);
    assertThat(state.getAwayUntil())
        .isCloseTo(windowStart.plusMinutes(10), within(1, ChronoUnit.SECONDS));
  }

  @Test
  void 일반_답장은_자리_비움_상태를_만들지_않는다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("네");

    replyService.processDueReplies();

    DmBotState state = reloadState();
    assertThat(state.getAwayUntil()).isNull();
    assertThat(state.getAwayReason()).isNull();
  }

  @Test
  void 자리_비움_중이면_답하지_않고_끝난_뒤로_미룬다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    LocalDateTime until = LocalDateTime.now().plusMinutes(5);
    DmBotState state = botStateRepository.findById(conversation.getId()).orElseThrow();
    state.startAway(until, DmBotAwayReason.LIMIT);
    em.flush();

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages()).hasSize(1);
    DmBotState after = reloadState();
    assertThat(after.getReplyDueAt()).isAfter(until);
    assertThat(after.getReplyDueAt()).isBefore(until.plusSeconds(31));
    assertThat(after.getAwayReason()).isEqualTo(DmBotAwayReason.LIMIT);   // 아직 유지
  }

  @Test
  void 자리_비움이_끝났으면_상태를_지우고_답한다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    DmBotState state = botStateRepository.findById(conversation.getId()).orElseThrow();
    state.startAway(LocalDateTime.now().minusSeconds(5), DmBotAwayReason.ERROR);
    em.flush();
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("다녀왔어요");

    replyService.processDueReplies();

    assertThat(latestMessages().get(0).getContent()).isEqualTo("다녀왔어요");
    DmBotState after = reloadState();
    assertThat(after.getAwayUntil()).isNull();
    assertThat(after.getAwayReason()).isNull();
  }

  @Test
  void 성공하면_연속_실패_횟수가_초기화된다() {
    humanSays("안녕");
    reserveReplyAfterFailures(2);
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("네");

    replyService.processDueReplies();

    assertThat(latestMessages().get(0).getContent()).isEqualTo("네");
    assertThat(reloadState().getReplyAttempts()).isZero();
  }

  @Test
  void 너무_긴_답장은_1000자로_자른다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("가".repeat(1500));

    replyService.processDueReplies();

    DmMessage reply = latestMessages().get(0);
    assertThat(reply.getSenderAvatarId()).isEqualTo(BOT_ID);
    assertThat(reply.getContent()).hasSize(1000);
  }

  @Test
  void 첫_답장에서_구간이_시작되고_한도는_10에서_20_사이다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("네");

    replyService.processDueReplies();

    DmBotState state = reloadState();
    assertThat(state.getWindowStartedAt()).isNotNull();
    assertThat(state.getWindowLimit()).isBetween(10, 20);
    assertThat(state.getWindowReplyCount()).isEqualTo(1);
  }

  @Test
  void 구간의_마지막_답장은_Gemini_없이_자리_비움_메시지다() {
    humanSays("안녕");
    reserveReplyInWindow(LocalDateTime.now().minusSeconds(1), LocalDateTime.now(), 3, 2);

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    DmMessage reply = latestMessages().get(0);
    assertThat(reply.getSenderAvatarId()).isEqualTo(BOT_ID);
    assertThat(DmBotAwayMessages.forBot(BOT_ID)).contains(reply.getContent());
    assertThat(reloadState().getWindowReplyCount()).isEqualTo(3);
  }

  @Test
  void 한도를_다_쓰면_답하지_않고_구간이_끝난_뒤로_미룬다() {
    humanSays("안녕");
    LocalDateTime windowStart = LocalDateTime.now();
    reserveReplyInWindow(LocalDateTime.now().minusSeconds(1), windowStart, 2, 2);

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages()).hasSize(1);   // 답장 없음
    DmBotState state = reloadState();
    assertThat(state.getReplyDueAt()).isAfter(windowStart.plusMinutes(10));
    assertThat(state.getReplyDueAt()).isBefore(windowStart.plusMinutes(10).plusSeconds(31));
  }

  @Test
  void 구간이_끝났으면_새_구간에서_다시_Gemini로_답한다() {
    humanSays("안녕");
    reserveReplyInWindow(LocalDateTime.now().minusSeconds(1),
        LocalDateTime.now().minusMinutes(11), 2, 2);
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("다시 왔어요");

    replyService.processDueReplies();

    DmMessage reply = latestMessages().get(0);
    assertThat(reply.getContent()).isEqualTo("다시 왔어요");
    DmBotState state = reloadState();
    assertThat(state.getWindowStartedAt()).isAfter(LocalDateTime.now().minusMinutes(1));
    assertThat(state.getWindowReplyCount()).isEqualTo(1);
    assertThat(state.getWindowLimit()).isBetween(10, 20);
  }

  @Test
  void 프롬프트에_봇의_세계관_설정이_들어간다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now().minusSeconds(1));
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("네");

    replyService.processDueReplies();

    ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
    verify(botPersonaProvider).generate(eq(BOT_ID), prompt.capture());
    assertThat(prompt.getValue()).contains("[세계관 설정]", "한스");
  }

  // 구간 상태를 미리 정해 두고 예약한다 (startedAt부터 시작한 구간에서 이미 count번 답장한 상태)
  private void reserveReplyInWindow(LocalDateTime dueAt, LocalDateTime startedAt,
      int limit, int count) {
    DmBotState state = DmBotState.create(conversation.getId(), BOT_ID);
    state.scheduleReply(dueAt);
    state.startWindow(startedAt, limit);
    for (int i = 0; i < count; i++) {
      state.recordReply();
    }
    botStateRepository.save(state);
    em.flush();
  }

  private DmBotState reloadState() {
    em.flush();
    em.clear();
    return botStateRepository.findById(conversation.getId()).orElseThrow();
  }
}