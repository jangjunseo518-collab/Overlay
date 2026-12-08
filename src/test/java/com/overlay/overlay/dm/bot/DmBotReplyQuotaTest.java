package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class DmBotReplyQuotaTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT_ID = 1000L;

  @Autowired DmBotReplyService replyService;
  @Autowired DmBotStateRepository botStateRepository;
  @Autowired DmConversationRepository conversationRepository;
  @Autowired DmMessageRepository messageRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  @PersistenceContext EntityManager em;

  @MockitoBean BotPersonaProvider botPersonaProvider;
  @MockitoBean DmBotQuotaService quotaService;

  User humanUser;
  Avatar human;
  DmConversation conversation;

  @BeforeEach
  void setUp() {
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    humanUser = saveUser();
    human = avatarRepository.save(Avatar.builder()
        .user(humanUser)
        .world(world)
        .name("여행자")
        .bio("소개")
        .build());
    conversation = conversationRepository.save(DmConversation.create(BOT_ID, human.getId()));
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("q" + n + "@test.com")
        .password("pw")
        .nickname("q" + n)
        .build());
  }

  private void humanSays(String content) {
    DmMessage m = messageRepository.save(
        DmMessage.create(conversation.getId(), human.getId(), content));
    conversation.onMessageSent(human.getId(), m.getId(), m.getCreatedAt());
  }

  private void reserveReply(LocalDateTime startedAt, int limit, int count) {
    DmBotState state = DmBotState.create(conversation.getId(), BOT_ID);
    state.scheduleReply(LocalDateTime.now().minusSeconds(1));
    state.startWindow(startedAt, limit);
    for (int i = 0; i < count; i++) {
      state.recordReply();
    }
    botStateRepository.save(state);
    em.flush();
  }

  private List<DmMessage> latestMessages() {
    em.flush();
    em.clear();
    return messageRepository.findByConversationIdAndIdGreaterThanOrderByIdDesc(
        conversation.getId(), 0L, PageRequest.of(0, 20));
  }

  private DmBotState reloadState() {
    em.flush();
    em.clear();
    return botStateRepository.findById(conversation.getId()).orElseThrow();
  }

  @Test
  void 한도_안이면_상대_계정으로_확인하고_Gemini로_답한다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now(), 15, 0);
    when(quotaService.tryAcquire(anyLong(), anyLong())).thenReturn(DmBotQuotaService.Result.OK);
    when(botPersonaProvider.generate(eq(BOT_ID), anyString())).thenReturn("네");

    replyService.processDueReplies();

    verify(quotaService).tryAcquire(BOT_ID, humanUser.getId());
    assertThat(latestMessages().get(0).getContent()).isEqualTo("네");
  }

  @Test
  void 분당_한도면_답장하지_않고_잠시_뒤로_미룬다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now(), 15, 0);
    when(quotaService.tryAcquire(anyLong(), anyLong()))
        .thenReturn(DmBotQuotaService.Result.MINUTE_LIMIT);

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages()).hasSize(1);
    DmBotState state = reloadState();
    assertThat(state.getReplyDueAt()).isAfter(LocalDateTime.now().plusSeconds(5));
    assertThat(state.getReplyDueAt()).isBefore(LocalDateTime.now().plusSeconds(27));
    assertThat(state.getWindowReplyCount()).isZero();   // 답장으로 세지 않는다
  }

  @Test
  void 키_일일_한도면_Gemini_없이_자리_비움_메시지로_대체한다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now(), 15, 0);
    when(quotaService.tryAcquire(anyLong(), anyLong()))
        .thenReturn(DmBotQuotaService.Result.KEY_LIMIT);

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    String text = latestMessages().get(0).getContent();
    assertThat(text).doesNotContain("{시각}").containsPattern("(오전|오후) \\d+시");
    assertThat(reloadState().getWindowReplyCount()).isEqualTo(1);
  }

  @Test
  void 일일_한도면_한도가_풀리는_시각까지_LIMIT_상태로_잠근다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now(), 15, 0);
    when(quotaService.tryAcquire(anyLong(), anyLong()))
        .thenReturn(DmBotQuotaService.Result.KEY_LIMIT);

    replyService.processDueReplies();

    DmBotState state = reloadState();
    assertThat(state.getAwayReason()).isEqualTo(DmBotAwayReason.LIMIT);
    assertThat(state.getAwayUntil()).isAfter(LocalDateTime.now());
    assertThat(state.getAwayUntil()).isBefore(LocalDateTime.now().plusHours(25));
  }

  @Test
  void 사용자_일일_한도여도_자리_비움_메시지로_대체한다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now(), 15, 0);
    when(quotaService.tryAcquire(anyLong(), anyLong()))
        .thenReturn(DmBotQuotaService.Result.USER_LIMIT);

    replyService.processDueReplies();

    verify(botPersonaProvider, never()).generate(any(), anyString());
    assertThat(latestMessages().get(0).getContent()).doesNotContain("{시각}");
    assertThat(reloadState().getAwayReason()).isEqualTo(DmBotAwayReason.LIMIT);
  }

  @Test
  void 구간의_마지막_답장은_호출이_없으니_한도를_확인하지_않는다() {
    humanSays("안녕");
    reserveReply(LocalDateTime.now(), 3, 2);

    replyService.processDueReplies();

    verify(quotaService, never()).tryAcquire(anyLong(), anyLong());
    assertThat(DmBotAwayMessages.forBot(BOT_ID)).contains(latestMessages().get(0).getContent());
  }
}