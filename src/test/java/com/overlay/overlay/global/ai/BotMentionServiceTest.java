package com.overlay.overlay.global.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.AffinityLevel;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class BotMentionServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT = 1000L;   // 마이그레이션으로 시드된 봇 캐릭터(다온)
  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

  @Autowired BotMentionService mentionService;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  @PersistenceContext EntityManager em;

  Avatar human;
  LocalDateTime now;

  @BeforeEach
  void setUp() {
    now = LocalDateTime.now(ZONE);
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    human = avatarRepository.save(Avatar.builder()
        .user(saveUser())
        .world(world)
        .name("여행자")
        .bio("소개")
        .build());
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("m" + n + "@test.com")
        .password("pw")
        .nickname("m" + n)
        .build());
  }

  private void insertAffinity(int score, LocalDateTime updatedAt, LocalDateTime lastMentionedAt) {
    String sql = lastMentionedAt == null
        ? "INSERT INTO bot_affinities (avatar_id, bot_avatar_id, score, today_gained, gained_date, updated_at) "
          + "VALUES (?1, ?2, ?3, 0, ?4, ?5)"
        : "INSERT INTO bot_affinities (avatar_id, bot_avatar_id, score, today_gained, gained_date, updated_at, last_mentioned_at) "
          + "VALUES (?1, ?2, ?3, 0, ?4, ?5, ?6)";
    var query = em.createNativeQuery(sql)
        .setParameter(1, human.getId())
        .setParameter(2, BOT)
        .setParameter(3, score)
        .setParameter(4, now.toLocalDate())
        .setParameter(5, updatedAt);
    if (lastMentionedAt != null) {
      query.setParameter(6, lastMentionedAt);
    }
    query.executeUpdate();
  }

  private void insertNote(boolean publicAllowed) {
    em.createNativeQuery("INSERT INTO bot_notes (avatar_id, bot_avatar_id, note, public_allowed, updated_at) "
            + "VALUES (?1, ?2, ?3, ?4, ?5)")
        .setParameter(1, human.getId())
        .setParameter(2, BOT)
        .setParameter(3, "고양이를 키워요")
        .setParameter(4, publicAllowed)
        .setParameter(5, now)
        .executeUpdate();
  }

  @Test
  void 친한_사이이고_공개를_허용한_소개글이_있으면_언급_대상이_된다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now, null);
    insertNote(true);

    var target = mentionService.findTarget(BOT);

    assertThat(target).isPresent();
    assertThat(target.get().name()).isEqualTo("여행자");
    assertThat(target.get().note()).isEqualTo("고양이를 키워요");
  }

  @Test
  void 공개를_허용하지_않은_소개글은_대상이_아니다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now, null);
    insertNote(false);

    assertThat(mentionService.findTarget(BOT)).isEmpty();
  }

  @Test
  void 소개글이_없으면_대상이_아니다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now, null);

    assertThat(mentionService.findTarget(BOT)).isEmpty();
  }

  @Test
  void 친한_사이가_아니면_대상이_아니다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE - 1, now, null);
    insertNote(true);

    assertThat(mentionService.findTarget(BOT)).isEmpty();
  }

  @Test
  void 오래_활동하지_않은_사람은_대상이_아니다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now.minusDays(BotMentionService.ACTIVE_DAYS + 1), null);
    insertNote(true);

    assertThat(mentionService.findTarget(BOT)).isEmpty();
  }

  @Test
  void 최근에_언급한_사람은_쉬는_기간이_지나야_다시_대상이_된다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now, now.minusDays(1));
    insertNote(true);

    assertThat(mentionService.findTarget(BOT)).isEmpty();
  }

  @Test
  void 쉬는_기간이_지나면_다시_대상이_된다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now,
        now.minusDays(BotMentionService.COOLDOWN_DAYS + 1));
    insertNote(true);

    assertThat(mentionService.findTarget(BOT)).isPresent();
  }

  @Test
  void 언급했다고_기록하면_바로_다시_대상이_되지_않는다() {
    insertAffinity(AffinityLevel.CLOSE_SCORE, now, null);
    insertNote(true);
    assertThat(mentionService.findTarget(BOT)).isPresent();

    mentionService.markMentioned(human.getId(), BOT);

    assertThat(mentionService.findTarget(BOT)).isEmpty();
  }
}