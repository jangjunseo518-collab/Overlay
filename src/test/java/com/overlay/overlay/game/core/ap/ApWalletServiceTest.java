package com.overlay.overlay.game.core.ap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

// 지급량과 상한은 ApPolicy 설정에서 읽는다 (설정을 바꿔도 이 테스트는 고치지 않아도 된다.
// 단, 하루 지급량이 상한보다 작다고 가정한다)
@TestPropertySource(properties = "game.enabled=true")
@Transactional
class ApWalletServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();

  // 한국 시간 2027-03-10 09:00 (게임 날짜 3/10)
  private static final Instant DAY1 = Instant.parse("2027-03-10T00:00:00Z");
  // 한국 시간 3/11 04:59 : 아직 3/10 로 센다
  private static final Instant JUST_BEFORE_RESET = Instant.parse("2027-03-10T19:59:00Z");
  // 한국 시간 3/11 05:00 : 하루가 바뀐다
  private static final Instant RESET = Instant.parse("2027-03-10T20:00:00Z");

  @Autowired ApWalletService walletService;
  @Autowired GameApLedgerRepository ledgerRepository;
  @Autowired ApPolicy policy;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  World world;
  Avatar avatar;

  @BeforeEach
  void setUp() {
    world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    avatar = saveAvatar("여행자");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("ap" + n + "@test.com")
        .password("pw")
        .nickname("ap" + n)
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

  @Test
  void 처음_열면_하루치를_받는다() {
    assertThat(walletService.balance(avatar.getId(), DAY1)).isEqualTo(policy.dailyGrant());

    List<GameApLedger> ledger = ledgerRepository.findByAvatarIdOrderByIdAsc(avatar.getId());
    assertThat(ledger).hasSize(1);
    assertThat(ledger.get(0).getReason()).isEqualTo(ApReason.INITIAL);
  }

  @Test
  void 같은_날_다시_열어도_늘지_않는다() {
    walletService.balance(avatar.getId(), DAY1);

    assertThat(walletService.balance(avatar.getId(), DAY1.plus(3, ChronoUnit.HOURS)))
        .isEqualTo(policy.dailyGrant());
  }

  @Test
  void 다음_날_열면_하루치를_더_받는다() {
    walletService.balance(avatar.getId(), DAY1);

    assertThat(walletService.balance(avatar.getId(), DAY1.plus(1, ChronoUnit.DAYS)))
        .isEqualTo(policy.dailyGrant() * 2);

    List<GameApLedger> ledger = ledgerRepository.findByAvatarIdOrderByIdAsc(avatar.getId());
    assertThat(ledger).extracting(GameApLedger::getReason)
        .containsExactly(ApReason.INITIAL, ApReason.DAILY_GRANT);
  }

  @Test
  void 오래_쉬면_상한까지만_채워진다() {
    walletService.balance(avatar.getId(), DAY1);

    assertThat(walletService.balance(avatar.getId(), DAY1.plus(30, ChronoUnit.DAYS)))
        .isEqualTo(policy.cap());
  }

  @Test
  void 하루는_새벽_5시에_바뀐다() {
    walletService.balance(avatar.getId(), DAY1);

    assertThat(walletService.balance(avatar.getId(), JUST_BEFORE_RESET))
        .isEqualTo(policy.dailyGrant());
    assertThat(walletService.balance(avatar.getId(), RESET))
        .isEqualTo(policy.dailyGrant() * 2);
  }

  @Test
  void AP를_쓰면_줄고_내역이_남는다() {
    walletService.balance(avatar.getId(), DAY1);

    int left = walletService.spend(avatar.getId(), 5, ApReason.CONTENT_ENTRY, "AS_LAB_S2", DAY1);

    assertThat(left).isEqualTo(policy.dailyGrant() - 5);
    List<GameApLedger> ledger = ledgerRepository.findByAvatarIdOrderByIdAsc(avatar.getId());
    GameApLedger last = ledger.get(ledger.size() - 1);
    assertThat(last.getDelta()).isEqualTo(-5);
    assertThat(last.getBalanceAfter()).isEqualTo(left);
    assertThat(last.getReason()).isEqualTo(ApReason.CONTENT_ENTRY);
    assertThat(last.getRef()).isEqualTo("AS_LAB_S2");
  }

  @Test
  void 모자라면_예외가_나고_AP는_그대로다() {
    walletService.balance(avatar.getId(), DAY1);

    assertThatThrownBy(() -> walletService.spend(
        avatar.getId(), policy.dailyGrant() + 1, ApReason.CONTENT_ENTRY, null, DAY1))
        .isInstanceOf(InsufficientApException.class);

    assertThat(walletService.balance(avatar.getId(), DAY1)).isEqualTo(policy.dailyGrant());
  }

  @Test
  void 보상은_상한을_넘어도_받고_다음_지급은_없다() {
    walletService.balance(avatar.getId(), DAY1);
    Instant later = DAY1.plus(30, ChronoUnit.DAYS);
    assertThat(walletService.balance(avatar.getId(), later)).isEqualTo(policy.cap());

    int after = walletService.add(avatar.getId(), 50, ApReason.QUEST_REWARD, "Q1", later);
    assertThat(after).isEqualTo(policy.cap() + 50);

    assertThat(walletService.balance(avatar.getId(), later.plus(1, ChronoUnit.DAYS)))
        .isEqualTo(policy.cap() + 50);
  }

  @Test
  void 양이_0_이하면_예외() {
    assertThatThrownBy(() -> walletService.spend(avatar.getId(), 0, ApReason.CONTENT_ENTRY,
        null, DAY1)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> walletService.add(avatar.getId(), -1, ApReason.QUEST_REWARD,
        null, DAY1)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void 아바타마다_지갑이_따로다() {
    Avatar other = saveAvatar("다른 여행자");
    walletService.balance(avatar.getId(), DAY1);
    walletService.balance(other.getId(), DAY1);

    walletService.spend(avatar.getId(), 5, ApReason.CONTENT_ENTRY, null, DAY1);

    assertThat(walletService.balance(other.getId(), DAY1)).isEqualTo(policy.dailyGrant());
  }
}