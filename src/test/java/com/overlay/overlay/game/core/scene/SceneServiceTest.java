package com.overlay.overlay.game.core.scene;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.game.core.ap.ApPolicy;
import com.overlay.overlay.game.core.ap.ApReason;
import com.overlay.overlay.game.core.ap.ApWalletService;
import com.overlay.overlay.game.core.content.load.ContentParser;
import com.overlay.overlay.game.core.content.load.ContentSet;
import com.overlay.overlay.game.core.content.load.ContentSyncService;
import com.overlay.overlay.game.core.content.load.ContentValidator;
import com.overlay.overlay.game.core.content.load.ContentYamlReader;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.game.core.level.LevelCurve;
import com.overlay.overlay.game.core.state.AvatarWorldStateService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

// 하루 지급량은 ApPolicy 설정에서 읽는다 (5 이상이라고 가정한다)
@TestPropertySource(properties = "game.enabled=true")
@Transactional
class SceneServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Instant NOW = Instant.parse("2027-03-10T00:00:00Z");

  private static final String YAML = """
      zone: {code: TS, name: 테스트, world_id: %d, start_place: TS_TOWN}
      weather_profiles:
        - code: TS_CITY
          name: 도시
          rules:
            - {seasons: [SPRING, SUMMER, AUTUMN], weights: {CLEAR: 80, RAIN: 20}}
            - {seasons: [WINTER], weights: {CLEAR: 80, SNOW: 20}}
      areas:
        - code: TS_WOODS
          name: 숲
          stage_move_ap: 3
          stages:
            - {code: TS_WOODS_S1, order: 10, name: 숲 초입, description: 초입이다}
            - {code: TS_WOODS_S2, order: 20, name: 깊은 숲, min_level: 3, description: 깊다}
            - {code: TS_WOODS_S3, order: 30, name: 숲 심장, min_level: 3, description: 심장이다}
      places:
        - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을, weather: TS_CITY}
        - {code: TS_TAVERN, name: 주점, kind: BUILDING, description: 시끌벅적한 곳}
      links:
        - {from: TS_TOWN, to: TS_TAVERN}
        - {from: TS_TOWN, to: TS_WOODS_S1, ap: 2}
      npcs:
        - code: TS_NPC_B
          name: 을
          home: TS_TAVERN
          mobility: STATIONARY
          description: 늘 있는 사람
          farewell: 또 오게.
          greetings: [어서 와., 오랜만이군.]
      """;

  private static final String NO_START = """
      zone: {code: TT, name: 두번째}
      places:
        - {code: TT_TOWN, name: 다른 마을, kind: TOWN, description: 시작 장소가 없는 곳}
      """;

  @Autowired SceneService sceneService;
  @Autowired ContentSyncService syncService;
  @Autowired ApWalletService walletService;
  @Autowired AvatarWorldStateService stateService;
  @Autowired GameZoneRepository zoneRepository;
  @Autowired ApPolicy policy;
  @Autowired LevelCurve curve;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  User owner;
  World world;
  Avatar avatar;

  @BeforeEach
  void setUp() {
    owner = saveUser();
    world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(owner)
        .build());
    avatar = avatarRepository.save(Avatar.builder()
        .user(owner)
        .world(world)
        .name("여행자")
        .bio("소개")
        .build());
    sync(YAML.formatted(world.getId()));
    sync(NO_START);
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("sc" + n + "@test.com")
        .password("pw")
        .nickname("sc" + n)
        .build());
  }

  private void sync(String yaml) {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(yaml));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    syncService.sync(set);
  }

  private SceneResponse scene() {
    return sceneService.scene(owner.getId(), avatar.getId(), "TS", NOW);
  }

  private SceneResponse move(String toPlace) {
    return sceneService.move(owner.getId(), avatar.getId(), "TS", toPlace, NOW);
  }

  private void assertError(ThrowingCallable call, ErrorCode code) {
    assertThatThrownBy(call).isInstanceOfSatisfying(CustomException.class,
        e -> assertThat(e.getErrorCode()).isEqualTo(code));
  }

  @Test
  void 처음_들어가면_시작_장소에_서고_갈_수_있는_곳이_보인다() {
    SceneResponse scene = scene();

    assertThat(scene.place().code()).isEqualTo("TS_TOWN");
    assertThat(scene.weather()).isNotNull();
    assertThat(scene.player().level()).isEqualTo(1);
    assertThat(scene.player().ap()).isEqualTo(policy.dailyGrant());
    assertThat(scene.exits()).extracting(SceneResponse.ExitInfo::placeCode)
        .containsExactlyInAnyOrder("TS_TAVERN", "TS_WOODS_S1");
  }

  @Test
  void 건물로_가는_길은_AP가_들지_않고_실내라_날씨가_없다() {
    SceneResponse scene = move("TS_TAVERN");

    assertThat(scene.place().code()).isEqualTo("TS_TAVERN");
    assertThat(scene.weather()).isNull();
    assertThat(scene.player().ap()).isEqualTo(policy.dailyGrant());
    assertThat(scene.npcs()).extracting(SceneResponse.NpcInfo::code)
        .containsExactly("TS_NPC_B");
    assertThat(scene.npcs().get(0).greeting()).isIn("어서 와.", "오랜만이군.");
  }

  @Test
  void 비용이_적힌_길은_AP를_깎는다() {
    SceneResponse scene = move("TS_WOODS_S1");

    assertThat(scene.place().code()).isEqualTo("TS_WOODS_S1");
    assertThat(scene.player().ap()).isEqualTo(policy.dailyGrant() - 2);
  }

  @Test
  void 단계_이동은_구역_비용이_들고_레벨이_모자라면_잠겨_있다() {
    SceneResponse inFront = move("TS_WOODS_S1");
    SceneResponse.ExitInfo next = inFront.exits().stream()
        .filter(e -> e.placeCode().equals("TS_WOODS_S2")).findFirst().orElseThrow();
    assertThat(next.apCost()).isEqualTo(3);
    assertThat(next.locked()).isTrue();

    assertError(() -> move("TS_WOODS_S2"), ErrorCode.GAME_LEVEL_TOO_LOW);

    Long zoneId = zoneRepository.findByCode("TS").orElseThrow().getId();
    stateService.gainExp(avatar.getId(), zoneId, curve.totalExpFor(3));
    SceneResponse scene = move("TS_WOODS_S2");

    assertThat(scene.place().code()).isEqualTo("TS_WOODS_S2");
    assertThat(scene.player().level()).isEqualTo(3);
    assertThat(scene.player().ap()).isEqualTo(policy.dailyGrant() - 2 - 3);
  }

  @Test
  void AP가_모자라면_이동하지_못하고_위치도_그대로다() {
    walletService.balance(avatar.getId(), NOW);
    walletService.spend(avatar.getId(), policy.dailyGrant() - 1, ApReason.CONTENT_ENTRY,
        null, NOW);

    assertError(() -> move("TS_WOODS_S1"), ErrorCode.GAME_AP_INSUFFICIENT);

    assertThat(scene().place().code()).isEqualTo("TS_TOWN");
  }

  @Test
  void 이어지지_않은_장소로는_갈_수_없다() {
    assertError(() -> move("TS_WOODS_S3"), ErrorCode.GAME_MOVE_NOT_ALLOWED);

    move("TS_TAVERN");
    assertError(() -> move("TS_WOODS_S1"), ErrorCode.GAME_MOVE_NOT_ALLOWED);
  }

  @Test
  void 남의_아바타로는_들어갈_수_없다() {
    User other = saveUser();

    assertError(() -> sceneService.scene(other.getId(), avatar.getId(), "TS", NOW),
        ErrorCode.AVATAR_FORBIDDEN);
  }

  @Test
  void 없는_세계관이나_시작_장소가_없는_세계관은_오류() {
    assertError(() -> sceneService.scene(owner.getId(), avatar.getId(), "XX", NOW),
        ErrorCode.GAME_ZONE_NOT_FOUND);
    assertError(() -> sceneService.scene(owner.getId(), avatar.getId(), "TT", NOW),
        ErrorCode.GAME_NO_START_PLACE);
  }

  @Test
  void SNS_세계관_번호로_연결된_게임_세계관을_찾는다() {
    assertThat(zoneRepository.findFirstByWorldIdAndActiveTrue(world.getId()))
        .hasValueSatisfying(z -> assertThat(z.getCode()).isEqualTo("TS"));
  }
}