package com.overlay.overlay.dm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.dto.DmSendRequest;
import com.overlay.overlay.dm.dto.DmSendToAvatarRequest;
import com.overlay.overlay.dm.dto.response.DmConversationDetailResponse;
import com.overlay.overlay.dm.dto.response.DmConversationResponse;
import com.overlay.overlay.dm.dto.response.DmMessageResponse;
import com.overlay.overlay.dm.repository.DmConversationRepository;
import com.overlay.overlay.dm.service.DmService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional   // 각 테스트가 끝나면 DB 변경을 되돌린다
class DmServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();

  @Autowired
  DmService dmService;
  @Autowired
  UserRepository userRepository;
  @Autowired
  WorldRepository worldRepository;
  @Autowired
  AvatarRepository avatarRepository;
  @Autowired
  DmConversationRepository conversationRepository;

  @PersistenceContext
  EntityManager em;

  User userA;
  User userB;
  Avatar avatarA;
  Avatar avatarB;

  @BeforeEach
  void setUp() {
    User creator = saveUser();
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(creator)
        .build());

    userA = saveUser();
    avatarA = saveAvatar(userA, world, "에이");
    userB = saveUser();
    avatarB = saveAvatar(userB, world, "비");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("u" + n + "@test.com")
        .password("pw")
        .nickname("u" + n)
        .build());
  }

  private Avatar saveAvatar(User user, World world, String name) {
    Avatar avatar = avatarRepository.save(Avatar.builder()
        .user(user)
        .world(world)
        .name(name)
        .bio("소개")
        .build());
    user.changeActiveAvatar(avatar);   // 활성 캐릭터로 지정
    return avatar;
  }

  private DmMessageResponse aSendsToB(String content) {
    return dmService.sendToAvatar(userA.getId(), avatarB.getId(), content, null);
  }

  private void deleteAvatarA() {
    userA.changeActiveAvatar(null);
    avatarRepository.delete(avatarA);
    em.flush();
    em.clear();
  }

  @Test
  void 첫_메시지를_보내면_방이_만들어지고_상대_목록에_안읽음으로_보인다() {
    DmMessageResponse sent = aSendsToB("안녕하세요");

    assertThat(sent.conversationId()).isNotNull();
    assertThat(sent.mine()).isTrue();
    assertThat(sent.content()).isEqualTo("안녕하세요");

    List<DmConversationResponse> list = dmService.getMyConversations(userB.getId());
    assertThat(list).hasSize(1);
    DmConversationResponse item = list.get(0);
    assertThat(item.partnerName()).isEqualTo("에이");
    assertThat(item.partnerCharacterId()).isEqualTo(avatarA.getId());
    assertThat(item.lastMessage()).isEqualTo("안녕하세요");
    assertThat(item.lastMessageMine()).isFalse();
    assertThat(item.unreadCount()).isEqualTo(1);
    assertThat(item.partnerLeft()).isFalse();
  }

  @Test
  void 어느_쪽이_먼저_보내도_같은_방을_쓴다() {
    DmMessageResponse first = aSendsToB("안녕");
    DmMessageResponse second = dmService.sendToAvatar(userB.getId(), avatarA.getId(), "반가워요", null);

    assertThat(second.conversationId()).isEqualTo(first.conversationId());
    assertThat(dmService.getMyConversations(userA.getId())).hasSize(1);
    assertThat(dmService.getMyConversations(userB.getId())).hasSize(1);
  }

  @Test
  void 방을_열면_읽음_처리되고_보낸_쪽에서_읽음_위치로_확인된다() {
    DmMessageResponse sent = aSendsToB("안녕");
    Long conversationId = sent.conversationId();

    DmConversationDetailResponse opened =
        dmService.getMessages(userB.getId(), conversationId, null, null, 30);
    assertThat(opened.messages()).hasSize(1);
    assertThat(opened.messages().get(0).mine()).isFalse();
    assertThat(dmService.getUnreadCount(userB.getId())).isZero();

    DmConversationDetailResponse aView =
        dmService.getMessages(userA.getId(), conversationId, null, null, 30);
    assertThat(aView.partnerLastReadId()).isEqualTo(sent.messageId());
  }

  @Test
  void 안읽음_총합은_받은_메시지_수다() {
    aSendsToB("하나");
    aSendsToB("둘");
    aSendsToB("셋");

    assertThat(dmService.getUnreadCount(userB.getId())).isEqualTo(3);
    assertThat(dmService.getUnreadCount(userA.getId())).isZero();   // 내가 보낸 건 안읽음이 아니다
  }

  @Test
  void 폴링은_afterId_이후의_새_메시지만_돌려준다() {
    DmMessageResponse m1 = aSendsToB("첫번째");
    Long conversationId = m1.conversationId();
    dmService.getMessages(userB.getId(), conversationId, null, null, 30);

    DmMessageResponse m2 = aSendsToB("두번째");

    DmConversationDetailResponse polled =
        dmService.getMessages(userB.getId(), conversationId, m1.messageId(), null, 30);
    assertThat(polled.messages()).hasSize(1);
    assertThat(polled.messages().get(0).messageId()).isEqualTo(m2.messageId());

    DmConversationDetailResponse nothingNew =
        dmService.getMessages(userB.getId(), conversationId, m2.messageId(), null, 30);
    assertThat(nothingNew.messages()).isEmpty();
  }

  @Test
  void 이전_메시지는_beforeId로_더_불러온다() {
    DmMessageResponse last = null;
    for (int i = 1; i <= 5; i++) {
      last = aSendsToB("메시지" + i);
    }
    Long conversationId = last.conversationId();

    DmConversationDetailResponse latest =
        dmService.getMessages(userB.getId(), conversationId, null, null, 2);
    assertThat(latest.messages()).extracting(DmMessageResponse::content)
        .containsExactly("메시지4", "메시지5");   // 오래된 순
    assertThat(latest.hasMoreOlder()).isTrue();

    Long oldestLoaded = latest.messages().get(0).messageId();
    DmConversationDetailResponse older =
        dmService.getMessages(userB.getId(), conversationId, null, oldestLoaded, 10);
    assertThat(older.messages()).extracting(DmMessageResponse::content)
        .containsExactly("메시지1", "메시지2", "메시지3");
    assertThat(older.hasMoreOlder()).isFalse();
  }

  @Test
  void 자기_자신에게는_보낼_수_없다() {
    assertThatThrownBy(() -> dmService.sendToAvatar(userA.getId(), avatarA.getId(), "혼잣말", null))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.DM_CANNOT_SEND_SELF);
  }

  @Test
  void 공백_메시지는_보낼_수_없다() {
    assertThatThrownBy(() -> aSendsToB("   "))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.DM_CONTENT_EMPTY);
  }

  @Test
  void 참여하지_않은_캐릭터는_방을_볼_수_없다() {
    DmMessageResponse sent = aSendsToB("비밀 대화");
    User userC = saveUser();
    saveAvatar(userC, worldRepository.findAll().get(0), "씨");

    assertThatThrownBy(() ->
        dmService.getMessages(userC.getId(), sent.conversationId(), null, null, 30))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.DM_FORBIDDEN);
  }

  @Test
  void 나가면_내_목록에서만_사라지고_상대_목록에는_남는다() {
    Long convId = dmService.sendToAvatar(userA.getId(), avatarB.getId(), "안녕", null).conversationId();

    dmService.leaveConversation(userA.getId(), convId);

    assertThat(dmService.getMyConversations(userA.getId())).isEmpty();
    var bList = dmService.getMyConversations(userB.getId());
    assertThat(bList).hasSize(1);
    assertThat(bList.get(0).partnerLeft()).isTrue();
  }

  @Test
  void 상대가_나간_방에는_메시지를_보낼_수_없다() {
    Long convId = dmService.sendToAvatar(userA.getId(), avatarB.getId(), "안녕", null).conversationId();
    dmService.leaveConversation(userA.getId(), convId);

    assertThatThrownBy(() -> dmService.sendToConversation(userB.getId(), convId, "답장", null))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.DM_PARTNER_LEFT);
  }

  @Test
  void 나간_사람이_다시_보내면_방이_되살아나고_이전_메시지는_안_보인다() {
    Long convId = dmService.sendToAvatar(userA.getId(), avatarB.getId(), "1번", null).conversationId();
    dmService.sendToConversation(userB.getId(), convId, "2번", null);

    dmService.leaveConversation(userA.getId(), convId);
    dmService.sendToAvatar(userA.getId(), avatarB.getId(), "3번", null);

    var aView = dmService.getMessages(userA.getId(), convId, null, null, 30);
    assertThat(aView.messages()).extracting(DmMessageResponse::content).containsExactly("3번");

    var bView = dmService.getMessages(userB.getId(), convId, null, null, 30);
    assertThat(bView.messages()).extracting(DmMessageResponse::content)
        .containsExactly("1번", "2번", "3번");
    assertThat(bView.partnerLeft()).isFalse();
  }

  @Test
  void 둘_다_나가면_방이_삭제된다() {
    Long convId = dmService.sendToAvatar(userA.getId(), avatarB.getId(), "안녕", null).conversationId();

    dmService.leaveConversation(userA.getId(), convId);
    dmService.leaveConversation(userB.getId(), convId);
    em.flush();
    em.clear();

    assertThat(conversationRepository.findById(convId)).isEmpty();
  }



  @Test
  void 상대_캐릭터가_삭제되면_방은_남고_알_수_없음으로_보인다() {
    aSendsToB("안녕");

    deleteAvatarA();

    List<DmConversationResponse> list = dmService.getMyConversations(userB.getId());
    assertThat(list).hasSize(1);
    assertThat(list.get(0).partnerName()).isEqualTo("알 수 없음");
    assertThat(list.get(0).partnerCharacterId()).isNull();
    assertThat(list.get(0).partnerLeft()).isTrue();
  }

  @Test
  void 삭제된_캐릭터가_보낸_메시지는_남고_보낸_사람만_비어_있다() {
    Long convId = aSendsToB("남아있어야 하는 메시지").conversationId();

    deleteAvatarA();

    DmConversationDetailResponse view =
        dmService.getMessages(userB.getId(), convId, null, null, 30);
    assertThat(view.messages()).hasSize(1);
    assertThat(view.messages().get(0).content()).isEqualTo("남아있어야 하는 메시지");
    assertThat(view.messages().get(0).senderCharacterId()).isNull();
    assertThat(view.messages().get(0).mine()).isFalse();
  }

  @Test
  void 정리_작업은_양쪽이_모두_없는_방만_지운다() {
    // B가 먼저 나가고, 그 뒤에 A 캐릭터가 삭제되면 양쪽 모두 없는 방이 된다
    Long convId = aSendsToB("안녕").conversationId();
    dmService.leaveConversation(userB.getId(), convId);
    deleteAvatarA();

    conversationRepository.deleteDeadConversations();
    em.flush();
    em.clear();

    assertThat(conversationRepository.findById(convId)).isEmpty();
  }

  @Test
  void 정리_작업은_한쪽이라도_남아있는_방은_지우지_않는다() {
    Long convId = aSendsToB("안녕").conversationId();
    deleteAvatarA();   // 상대(B)는 그대로 남아 있다

    conversationRepository.deleteDeadConversations();
    em.flush();
    em.clear();

    assertThat(conversationRepository.findById(convId)).isPresent();
  }

  @Test
  void 이미_대화한_상대의_방_ID를_양쪽에서_찾을_수_있다() {
    Long convId = aSendsToB("안녕").conversationId();

    assertThat(dmService.findConversationIdWith(userA.getId(), avatarB.getId()))
        .isEqualTo(convId);
    assertThat(dmService.findConversationIdWith(userB.getId(), avatarA.getId()))
        .isEqualTo(convId);
  }

  @Test
  void 대화한_적_없는_상대는_방_ID가_없다() {
    assertThat(dmService.findConversationIdWith(userA.getId(), avatarB.getId()))
        .isNull();
  }

  @Test
  void markRead가_false면_가져가도_읽음_처리되지_않는다() {
    DmMessageResponse sent = aSendsToB("안녕");
    Long conversationId = sent.conversationId();

    DmConversationDetailResponse bView =
        dmService.getMessages(userB.getId(), conversationId, null, null, 30, false);
    assertThat(bView.messages()).hasSize(1);

    assertThat(dmService.getUnreadCount(userB.getId())).isEqualTo(1);
    DmConversationDetailResponse aView =
        dmService.getMessages(userA.getId(), conversationId, null, null, 30);
    assertThat(aView.partnerLastReadId()).isZero();   // 아직 상대가 안 읽은 것으로 보인다
  }

  @Test
  void afterId와_함께_markRead를_보내면_새_메시지가_없어도_그_위치까지_읽음_처리된다() {
    DmMessageResponse sent = aSendsToB("안녕");
    Long conversationId = sent.conversationId();
    dmService.getMessages(userB.getId(), conversationId, null, null, 30, false);

    DmConversationDetailResponse marked =
        dmService.getMessages(userB.getId(), conversationId, sent.messageId(), null, 30, true);
    assertThat(marked.messages()).isEmpty();

    assertThat(dmService.getUnreadCount(userB.getId())).isZero();
    DmConversationDetailResponse aView =
        dmService.getMessages(userA.getId(), conversationId, null, null, 30);
    assertThat(aView.partnerLastReadId()).isEqualTo(sent.messageId());
  }

  @Test
  void 존재하지_않는_큰_afterId를_보내도_실제_마지막_메시지까지만_읽음_처리된다() {
    DmMessageResponse first = aSendsToB("하나");
    Long conversationId = first.conversationId();

    dmService.getMessages(userB.getId(), conversationId, 999_999_999L, null, 30, true);

    DmConversationDetailResponse aView =
        dmService.getMessages(userA.getId(), conversationId, null, null, 30);
    assertThat(aView.partnerLastReadId()).isEqualTo(first.messageId());

    DmMessageResponse second = aSendsToB("둘");   // 이후 메시지는 여전히 안 읽은 상태여야 한다
    assertThat(dmService.getUnreadCount(userB.getId())).isEqualTo(1);
    assertThat(second.messageId()).isGreaterThan(first.messageId());
  }

}