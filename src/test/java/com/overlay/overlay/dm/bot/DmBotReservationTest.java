package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.entity.DmBotAwayReason;
import com.overlay.overlay.dm.entity.DmBotState;
import com.overlay.overlay.dm.entity.DmMessage;
import com.overlay.overlay.dm.repository.DmBotStateRepository;
import com.overlay.overlay.dm.repository.DmMessageRepository;
import com.overlay.overlay.dm.service.DmService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class DmBotReservationTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT_ID = 1000L;   // 시드된 봇 캐릭터(다온)

  @Autowired DmService dmService;
  @Autowired DmBotStateRepository botStateRepository;
  @Autowired DmMessageRepository messageRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  @PersistenceContext EntityManager em;

  User user;
  Avatar human;
  Avatar otherHuman;

  @BeforeEach
  void setUp() {
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    user = saveUser();
    human = saveAvatar(user, world, "여행자");
    otherHuman = saveAvatar(saveUser(), world, "다른사람");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("b" + n + "@test.com")
        .password("pw")
        .nickname("b" + n)
        .build());
  }

  private Avatar saveAvatar(User u, World world, String name) {
    Avatar avatar = avatarRepository.save(Avatar.builder()
        .user(u)
        .world(world)
        .name(name)
        .bio("소개")
        .build());
    u.changeActiveAvatar(avatar);
    return avatar;
  }

  private Long sendToBot(String content) {
    return dmService.sendToAvatar(user.getId(), BOT_ID, content, null).conversationId();
  }

  private DmBotState stateOf(Long conversationId) {
    em.flush();
    em.clear();
    return botStateRepository.findById(conversationId).orElseThrow();
  }

  @Test
  void 봇에게_보내면_5초에서_10초_사이로_답장이_예약된다() {
    LocalDateTime before = LocalDateTime.now();

    Long conversationId = sendToBot("안녕");

    LocalDateTime dueAt = stateOf(conversationId).getReplyDueAt();
    assertThat(dueAt).isNotNull();
    assertThat(dueAt).isAfterOrEqualTo(before.plusSeconds(4));
    assertThat(dueAt).isBeforeOrEqualTo(LocalDateTime.now().plusSeconds(11));
    assertThat(stateOf(conversationId).getBotAvatarId()).isEqualTo(BOT_ID);
  }

  @Test
  void 연달아_보내도_예약_시각은_첫_메시지_기준으로_유지된다() {
    Long conversationId = sendToBot("하나");
    LocalDateTime first = stateOf(conversationId).getReplyDueAt();

    sendToBot("둘");
    sendToBot("셋");

    assertThat(stateOf(conversationId).getReplyDueAt()).isEqualTo(first);
  }

  @Test
  void 사람에게_보내면_예약이_만들어지지_않는다() {
    Long conversationId = dmService.sendToAvatar(user.getId(), otherHuman.getId(), "안녕", null)
        .conversationId();
    em.flush();
    em.clear();

    assertThat(botStateRepository.findById(conversationId)).isEmpty();
  }

  @Test
  void 봇이_답하기_전에는_10개까지만_보낼_수_있다() {
    for (int i = 1; i <= 10; i++) {
      sendToBot("메시지 " + i);
    }

    assertThatThrownBy(() -> sendToBot("열한번째"))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.DM_BOT_PENDING_LIMIT);
  }

  @Test
  void 봇이_답하면_다시_보낼_수_있다() {
    Long conversationId = null;
    for (int i = 1; i <= 10; i++) {
      conversationId = sendToBot("메시지 " + i);
    }
    messageRepository.save(DmMessage.create(conversationId, BOT_ID, "답장이에요"));

    Long again = sendToBot("다시 보내기");

    assertThat(again).isEqualTo(conversationId);
  }

  @Test
  void 나갔다_다시_방을_만들면_나가기_전_메시지는_연속_전송에_세지_않는다() {
    Long conversationId = null;
    for (int i = 1; i <= 10; i++) {
      conversationId = sendToBot("메시지 " + i);
    }
    dmService.leaveConversation(user.getId(), conversationId);

    Long again = sendToBot("다시 왔어요");

    assertThat(again).isEqualTo(conversationId);
  }

  @Test
  void 대화_조회에_봇의_자리_비움_남은_시간과_이유가_담긴다() {
    Long conversationId = sendToBot("안녕");
    botStateRepository.findById(conversationId).orElseThrow()
        .startAway(LocalDateTime.now().plusMinutes(5), DmBotAwayReason.COOLDOWN);
    em.flush();
    em.clear();

    var detail = dmService.getMessages(user.getId(), conversationId, null, null, 30);

    assertThat(detail.botAwaySeconds()).isBetween(295L, 300L);
    assertThat(detail.botAwayReason()).isEqualTo("COOLDOWN");
  }

  @Test
  void 자리_비움이_아니거나_이미_끝났으면_0과_null이다() {
    Long conversationId = sendToBot("안녕");
    var normal = dmService.getMessages(user.getId(), conversationId, null, null, 30);
    assertThat(normal.botAwaySeconds()).isZero();
    assertThat(normal.botAwayReason()).isNull();

    botStateRepository.findById(conversationId).orElseThrow()
        .startAway(LocalDateTime.now().minusSeconds(1), DmBotAwayReason.ERROR);
    em.flush();
    em.clear();
    var expired = dmService.getMessages(user.getId(), conversationId, null, null, 30);
    assertThat(expired.botAwaySeconds()).isZero();
    assertThat(expired.botAwayReason()).isNull();
  }

  @Test
  void 사람과의_대화는_자리_비움이_없다() {
    Long conversationId = dmService.sendToAvatar(user.getId(), otherHuman.getId(), "안녕", null)
        .conversationId();

    var detail = dmService.getMessages(user.getId(), conversationId, null, null, 30);

    assertThat(detail.botAwaySeconds()).isZero();
    assertThat(detail.botAwayReason()).isNull();
  }

}