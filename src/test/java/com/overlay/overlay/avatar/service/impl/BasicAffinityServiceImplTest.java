package com.overlay.overlay.avatar.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.AffinityAction;
import com.overlay.overlay.avatar.entity.AffinityLevel;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.BotAffinity;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotAffinityRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

// 점수와 하루 상한은 AffinityAction, BotAffinity.DAILY_CAP에서 읽는다.
// 그래서 점수 설정을 바꿔도 이 테스트는 고치지 않아도 된다.
@Transactional
class BasicAffinityServiceImplTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT = 1000L;   // 마이그레이션으로 시드된 봇 캐릭터(다온)
  private static final int MAX_TRIES = 100;

  @Autowired AffinityService affinityService;
  @Autowired BotAffinityRepository affinityRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  World world;
  Avatar human;

  @BeforeEach
  void setUp() {
    world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    human = saveAvatar("여행자");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("a" + n + "@test.com")
        .password("pw")
        .nickname("a" + n)
        .build());
  }

  private Avatar saveAvatar(String name) {
    return avatarRepository.save(Avatar.builder()
        .user(saveUser())
        .world(world)
        .name(name)
        .bio("소개")
        .build());
  }

  private int score() {
    return affinityService.getScore(human.getId(), BOT);
  }

  // 오늘 상한에 닿을 때까지 서로 다른 글에 댓글을 단다. 마지막 글 번호를 돌려준다
  private long commentUntilCap() {
    long postId = 0;
    while (score() < BotAffinity.DAILY_CAP && postId < MAX_TRIES) {
      affinityService.recordComment(human.getId(), BOT, ++postId);
    }
    return postId;
  }

  private void makeYesterday() {
    BotAffinity affinity = affinityRepository
        .findByAvatarIdAndBotAvatarId(human.getId(), BOT).orElseThrow();
    ReflectionTestUtils.setField(affinity, "gainedDate",
        LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(1));
  }

  @Test
  void DM은_그날_첫_번째만_점수가_오른다() {
    affinityService.recordDm(human.getId(), BOT);
    affinityService.recordDm(human.getId(), BOT);
    affinityService.recordDm(human.getId(), BOT);

    assertThat(score()).isEqualTo(AffinityAction.DM.points());
  }

  @Test
  void 좋아요는_글_하나당_한_번만_올라간다() {
    affinityService.recordLike(human.getId(), BOT, 1L);
    affinityService.recordLike(human.getId(), BOT, 1L);
    assertThat(score()).isEqualTo(AffinityAction.LIKE.points());

    affinityService.recordLike(human.getId(), BOT, 2L);
    assertThat(score()).isEqualTo(AffinityAction.LIKE.points() * 2);
  }

  @Test
  void 같은_글에_댓글과_답글은_각각_한_번씩_올라간다() {
    affinityService.recordComment(human.getId(), BOT, 1L);
    affinityService.recordComment(human.getId(), BOT, 1L);
    assertThat(score()).isEqualTo(AffinityAction.COMMENT.points());

    affinityService.recordReply(human.getId(), BOT, 1L);
    affinityService.recordReply(human.getId(), BOT, 1L);
    assertThat(score())
        .isEqualTo(AffinityAction.COMMENT.points() + AffinityAction.REPLY.points());
  }

  @Test
  void 하루_상한을_넘어_올라가지_않는다() {
    long lastPostId = commentUntilCap();
    assertThat(score()).isEqualTo(BotAffinity.DAILY_CAP);

    affinityService.recordComment(human.getId(), BOT, lastPostId + 1);
    assertThat(score()).isEqualTo(BotAffinity.DAILY_CAP);
  }

  @Test
  void 점수가_남은_상한보다_크면_남은_만큼만_올라간다() {
    affinityService.recordLike(human.getId(), BOT, 1L);
    int before = score();

    // 오늘 받은 점수를 상한보다 1점 모자란 상태로 만든다
    BotAffinity affinity = affinityRepository
        .findByAvatarIdAndBotAvatarId(human.getId(), BOT).orElseThrow();
    ReflectionTestUtils.setField(affinity, "todayGained", BotAffinity.DAILY_CAP - 1);

    affinityService.recordComment(human.getId(), BOT, 2L);

    assertThat(score()).isEqualTo(before + 1);
  }

  @Test
  void 상한에_막혀_점수를_못_받은_글은_다음날_다시_받을_수_있다() {
    long lastPostId = commentUntilCap();
    long blockedPostId = lastPostId + 1;

    affinityService.recordComment(human.getId(), BOT, blockedPostId);   // 상한에 막혀 0점
    assertThat(score()).isEqualTo(BotAffinity.DAILY_CAP);

    makeYesterday();

    affinityService.recordComment(human.getId(), BOT, blockedPostId);   // 어제는 못 받은 글
    int expected = BotAffinity.DAILY_CAP + AffinityAction.COMMENT.points();
    assertThat(score()).isEqualTo(expected);

    affinityService.recordComment(human.getId(), BOT, 1L);   // 이미 받은 글은 그대로
    assertThat(score()).isEqualTo(expected);
  }

  @Test
  void 봇이_아닌_상대에게는_쌓이지_않는다() {
    Avatar otherHuman = saveAvatar("다른 여행자");

    affinityService.recordComment(human.getId(), otherHuman.getId(), 1L);

    assertThat(affinityService.getScore(human.getId(), otherHuman.getId())).isZero();
  }

  @Test
  void 점수가_없으면_낯선_사이다() {
    assertThat(affinityService.getLevel(human.getId(), BOT)).isEqualTo(AffinityLevel.STRANGER);
  }

  @Test
  void 소개글과_팔로우는_각각_한_번만_점수가_오른다() {
    affinityService.recordNote(human.getId(), BOT);
    affinityService.recordNote(human.getId(), BOT);
    assertThat(score()).isEqualTo(AffinityAction.NOTE.points());

    affinityService.recordFollow(human.getId(), BOT);
    affinityService.recordFollow(human.getId(), BOT);
    assertThat(score())
        .isEqualTo(AffinityAction.NOTE.points() + AffinityAction.FOLLOW.points());
  }

  @Test
  void 소개글과_팔로우는_하루_상한에_포함되지_않는다() {
    commentUntilCap();
    assertThat(score()).isEqualTo(BotAffinity.DAILY_CAP);

    affinityService.recordNote(human.getId(), BOT);
    affinityService.recordFollow(human.getId(), BOT);

    assertThat(score()).isEqualTo(
        BotAffinity.DAILY_CAP + AffinityAction.NOTE.points() + AffinityAction.FOLLOW.points());
  }

  @Test
  void 보너스를_받아도_오늘_받을_수_있는_상한은_줄지_않는다() {
    affinityService.recordNote(human.getId(), BOT);
    affinityService.recordFollow(human.getId(), BOT);

    BotAffinity affinity = affinityRepository
        .findByAvatarIdAndBotAvatarId(human.getId(), BOT).orElseThrow();
    assertThat(affinity.remainingToday(LocalDate.now(ZoneId.of("Asia/Seoul"))))
        .isEqualTo(BotAffinity.DAILY_CAP);
  }


}