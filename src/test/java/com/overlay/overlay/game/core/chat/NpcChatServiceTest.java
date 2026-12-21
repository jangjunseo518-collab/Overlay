package com.overlay.overlay.game.core.chat;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GameZone;
import com.overlay.overlay.game.core.content.load.ContentParser;
import com.overlay.overlay.game.core.content.load.ContentSet;
import com.overlay.overlay.game.core.content.load.ContentSyncService;
import com.overlay.overlay.game.core.content.load.ContentValidator;
import com.overlay.overlay.game.core.content.load.ContentYamlReader;
import com.overlay.overlay.game.core.content.repository.GameNpcRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

// 한 구간에 허용되는 횟수는 ChatPolicy 설정에서 읽는다 (기본 3회, 60분)
@TestPropertySource(properties = "game.enabled=true")
@Transactional
class NpcChatServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Instant NOW = Instant.parse("2027-03-10T09:30:00Z");

  private static final String YAML = """
      zone: {code: TC, name: 대화 테스트}
      places:
        - {code: TC_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
      npcs:
        - code: TC_NPC_A
          name: 갑
          home: TC_TOWN
          mobility: STATIONARY
          description: 첫째
          farewell: 안녕.
        - code: TC_NPC_B
          name: 을
          home: TC_TOWN
          mobility: STATIONARY
          description: 둘째
          farewell: 안녕.
      """;

  @Autowired NpcChatLimitService limitService;
  @Autowired NpcChatHistoryService historyService;
  @Autowired ChatPolicy policy;
  @Autowired ContentSyncService syncService;
  @Autowired GameZoneRepository zoneRepository;
  @Autowired GameNpcRepository npcRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  Avatar avatar;
  Avatar other;
  Long npcA;
  Long npcB;

  @BeforeEach
  void setUp() {
    User owner = saveUser();
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(owner)
        .build());
    avatar = saveAvatar(owner, world, "여행자");
    other = saveAvatar(owner, world, "동행자");

    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(YAML));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    syncService.sync(set);

    GameZone zone = zoneRepository.findByCode("TC").orElseThrow();
    List<GameNpc> npcs = npcRepository.findByZoneId(zone.getId());
    npcA = npcs.stream().filter(n -> n.getCode().equals("TC_NPC_A")).findFirst().orElseThrow()
        .getId();
    npcB = npcs.stream().filter(n -> n.getCode().equals("TC_NPC_B")).findFirst().orElseThrow()
        .getId();
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("chat" + n + "@test.com")
        .password("pw")
        .nickname("chat" + n)
        .build());
  }

  private Avatar saveAvatar(User owner, World world, String name) {
    return avatarRepository.save(Avatar.builder()
        .user(owner)
        .world(world)
        .name(name)
        .bio("소개")
        .build());
  }

  @Test
  void 처음에는_횟수가_모두_남아_있다() {
    NpcChatLimitService.Status status = limitService.status(avatar.getId(), npcA, NOW);

    assertThat(status.used()).isZero();
    assertThat(status.remaining()).isEqualTo(policy.limit());
  }

  @Test
  void 허용된_횟수까지만_잡을_수_있다() {
    for (int i = 0; i < policy.limit(); i++) {
      assertThat(limitService.reserve(avatar.getId(), npcA, NOW).granted()).isTrue();
    }

    NpcChatLimitService.Reservation over = limitService.reserve(avatar.getId(), npcA, NOW);

    assertThat(over.granted()).isFalse();
    assertThat(over.status().remaining()).isZero();
    assertThat(limitService.status(avatar.getId(), npcA, NOW).used()).isEqualTo(policy.limit());
  }

  @Test
  void 횟수를_다_쓴_뒤_다음_구간이_되면_다시_채워진다() {
    for (int i = 0; i < policy.limit(); i++) {
      limitService.reserve(avatar.getId(), npcA, NOW);
    }
    Instant nextWindow = NOW.plusSeconds(policy.windowMinutes() * 60L);

    NpcChatLimitService.Reservation again = limitService.reserve(avatar.getId(), npcA, nextWindow);

    assertThat(again.granted()).isTrue();
    assertThat(again.status().used()).isEqualTo(1);
  }

  @Test
  void NPC마다_따로_센다() {
    for (int i = 0; i < policy.limit(); i++) {
      limitService.reserve(avatar.getId(), npcA, NOW);
    }

    assertThat(limitService.reserve(avatar.getId(), npcA, NOW).granted()).isFalse();
    assertThat(limitService.reserve(avatar.getId(), npcB, NOW).granted()).isTrue();
  }

  @Test
  void 아바타마다_따로_센다() {
    for (int i = 0; i < policy.limit(); i++) {
      limitService.reserve(avatar.getId(), npcA, NOW);
    }

    assertThat(limitService.reserve(other.getId(), npcA, NOW).granted()).isTrue();
  }

  @Test
  void 돌려준_횟수는_다시_쓸_수_있다() {
    NpcChatLimitService.Reservation first = limitService.reserve(avatar.getId(), npcA, NOW);

    limitService.release(avatar.getId(), npcA, first.windowIndex());

    assertThat(limitService.status(avatar.getId(), npcA, NOW).used()).isZero();
  }

  @Test
  void 횟수가_0일_때_돌려줘도_음수가_되지_않는다() {
    NpcChatLimitService.Reservation first = limitService.reserve(avatar.getId(), npcA, NOW);
    limitService.release(avatar.getId(), npcA, first.windowIndex());

    limitService.release(avatar.getId(), npcA, first.windowIndex());

    assertThat(limitService.status(avatar.getId(), npcA, NOW).used()).isZero();
  }

  @Test
  void 횟수가_다시_채워지는_시각은_구간_끝이다() {
    NpcChatLimitService.Status status = limitService.status(avatar.getId(), npcA, NOW);

    assertThat(status.resetsAt()).isEqualTo(ChatWindow.of(NOW, policy.windowMinutes()).end());
  }

  @Test
  void 대화_기록은_오래된_순서로_최근_것만_불러온다() {
    historyService.add(avatar.getId(), npcA, ChatRole.USER, "하나");
    historyService.add(avatar.getId(), npcA, ChatRole.NPC, "둘");
    historyService.add(avatar.getId(), npcA, ChatRole.USER, "셋");
    historyService.add(avatar.getId(), npcB, ChatRole.USER, "다른 NPC");

    List<GameNpcChatMessage> recent = historyService.recent(avatar.getId(), npcA, 2);

    assertThat(recent).extracting(GameNpcChatMessage::getText).containsExactly("둘", "셋");
    assertThat(recent).extracting(GameNpcChatMessage::getRole)
        .containsExactly(ChatRole.NPC, ChatRole.USER);
  }
}