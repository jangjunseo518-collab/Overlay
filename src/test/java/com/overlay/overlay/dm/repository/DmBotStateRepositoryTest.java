package com.overlay.overlay.dm.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.entity.DmBotState;
import com.overlay.overlay.dm.entity.DmConversation;
import com.overlay.overlay.dm.repository.DmBotStateRepository;
import com.overlay.overlay.dm.repository.DmConversationRepository;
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
import org.springframework.transaction.annotation.Transactional;

@Transactional
class DmBotStateRepositoryTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 15, 0, 0);

  @Autowired DmBotStateRepository botStateRepository;
  @Autowired DmConversationRepository conversationRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  @PersistenceContext EntityManager em;

  World world;
  Avatar bot;

  @BeforeEach
  void setUp() {
    User owner = saveUser();
    world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(owner)
        .build());
    bot = saveAvatar(owner, "봇");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("b" + n + "@test.com")
        .password("pw")
        .nickname("b" + n)
        .build());
  }

  private Avatar saveAvatar(User user, String name) {
    return avatarRepository.save(Avatar.builder()
        .user(user)
        .world(world)
        .name(name)
        .bio("소개")
        .build());
  }

  // 봇과 새 사용자 캐릭터 사이의 방을 만든다
  private DmConversation newConversation() {
    Avatar human = saveAvatar(saveUser(), "사람" + COUNTER.incrementAndGet());
    return conversationRepository.save(DmConversation.create(bot.getId(), human.getId()));
  }

  @Test
  void 저장하고_다시_읽으면_값이_그대로다() {
    DmConversation conv = newConversation();
    DmBotState state = DmBotState.create(conv.getId(), bot.getId());
    state.scheduleReply(NOW.plusSeconds(30));
    state.startWindow(NOW, 14);
    state.recordReply();
    botStateRepository.save(state);
    em.flush();
    em.clear();

    DmBotState found = botStateRepository.findById(conv.getId()).orElseThrow();

    assertThat(found.getBotAvatarId()).isEqualTo(bot.getId());
    assertThat(found.getReplyDueAt()).isEqualTo(NOW.plusSeconds(30));
    assertThat(found.getWindowStartedAt()).isEqualTo(NOW);
    assertThat(found.getWindowLimit()).isEqualTo(14);
    assertThat(found.getWindowReplyCount()).isEqualTo(1);
  }

  @Test
  void 답장_시각이_된_방만_오래된_순으로_조회한다() {
    DmConversation c1 = newConversation();
    DmConversation c2 = newConversation();
    DmConversation c3 = newConversation();
    DmConversation c4 = newConversation();

    DmBotState s1 = DmBotState.create(c1.getId(), bot.getId());
    s1.scheduleReply(NOW.minusSeconds(10));
    DmBotState s2 = DmBotState.create(c2.getId(), bot.getId());
    s2.scheduleReply(NOW.minusSeconds(60));       // 가장 오래됨
    DmBotState s3 = DmBotState.create(c3.getId(), bot.getId());
    s3.scheduleReply(NOW.plusSeconds(30));        // 아직 아님
    DmBotState s4 = DmBotState.create(c4.getId(), bot.getId());   // 예약 없음
    botStateRepository.saveAll(List.of(s1, s2, s3, s4));
    em.flush();
    em.clear();

    List<DmBotState> due = botStateRepository
        .findByReplyDueAtLessThanEqualOrderByReplyDueAtAsc(NOW, PageRequest.of(0, 10));

    assertThat(due).extracting(DmBotState::getConversationId)
        .containsExactly(c2.getId(), c1.getId());
  }

  @Test
  void 방이_삭제되면_상태도_함께_삭제된다() {
    DmConversation conv = newConversation();
    botStateRepository.save(DmBotState.create(conv.getId(), bot.getId()));
    em.flush();
    em.clear();

    em.createNativeQuery("DELETE FROM dm_conversations WHERE id = :id")
        .setParameter("id", conv.getId())
        .executeUpdate();
    em.clear();

    assertThat(botStateRepository.findById(conv.getId())).isEmpty();
  }
}