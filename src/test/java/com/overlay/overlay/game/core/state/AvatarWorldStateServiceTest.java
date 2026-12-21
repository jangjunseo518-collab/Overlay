package com.overlay.overlay.game.core.state;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.load.ContentParser;
import com.overlay.overlay.game.core.content.load.ContentSet;
import com.overlay.overlay.game.core.content.load.ContentSyncService;
import com.overlay.overlay.game.core.content.load.ContentValidator;
import com.overlay.overlay.game.core.content.load.ContentYamlReader;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.game.core.level.LevelCurve;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@TestPropertySource(properties = "game.enabled=true")
@Transactional
class AvatarWorldStateServiceTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();

  private static final String ZONE_A = """
      zone: {code: TS, name: 테스트}
      places:
        - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
        - {code: TS_TAVERN, name: 주점, kind: BUILDING, description: 시끌벅적한 곳}
      """;
  private static final String ZONE_B = """
      zone: {code: TT, name: 두번째}
      places:
        - {code: TT_TOWN, name: 다른 마을, kind: TOWN, description: 다른 세계의 마을}
      """;

  @Autowired AvatarWorldStateService stateService;
  @Autowired ContentSyncService syncService;
  @Autowired GameZoneRepository zoneRepository;
  @Autowired GamePlaceRepository placeRepository;
  @Autowired LevelCurve curve;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  Avatar avatar;
  Long zoneA;
  Long zoneB;
  Map<String, Long> placeIds = new HashMap<>();

  @BeforeEach
  void setUp() {
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    avatar = avatarRepository.save(Avatar.builder()
        .user(saveUser())
        .world(world)
        .name("여행자")
        .bio("소개")
        .build());

    zoneA = sync(ZONE_A, "TS");
    zoneB = sync(ZONE_B, "TT");
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("st" + n + "@test.com")
        .password("pw")
        .nickname("st" + n)
        .build());
  }

  private Long sync(String yaml, String zoneCode) {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(yaml));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    syncService.sync(set);

    Long zoneId = zoneRepository.findByCode(zoneCode).orElseThrow().getId();
    for (GamePlace p : placeRepository.findByZoneId(zoneId)) {
      placeIds.put(p.getCode(), p.getId());
    }
    return zoneId;
  }

  @Test
  void 처음_조회하면_레벨_1에_경험치_0이고_위치가_없다() {
    GameAvatarWorldState state = stateService.getOrCreate(avatar.getId(), zoneA);

    assertThat(state.getLevel()).isEqualTo(1);
    assertThat(state.getExp()).isZero();
    assertThat(state.getCurrentPlaceId()).isNull();
  }

  @Test
  void 다시_조회해도_같은_상태가_나온다() {
    Long first = stateService.getOrCreate(avatar.getId(), zoneA).getId();

    assertThat(stateService.getOrCreate(avatar.getId(), zoneA).getId()).isEqualTo(first);
  }

  @Test
  void 경험치가_차면_레벨이_오른다() {
    long toLevel2 = curve.totalExpFor(2);

    assertThat(stateService.gainExp(avatar.getId(), zoneA, toLevel2 - 1).getLevel())
        .isEqualTo(1);
    GameAvatarWorldState state = stateService.gainExp(avatar.getId(), zoneA, 1);

    assertThat(state.getLevel()).isEqualTo(2);
    assertThat(state.getExp()).isEqualTo(toLevel2);
  }

  @Test
  void 한_번에_많이_얻으면_여러_레벨이_오른다() {
    GameAvatarWorldState state =
        stateService.gainExp(avatar.getId(), zoneA, curve.totalExpFor(5));

    assertThat(state.getLevel()).isEqualTo(5);
  }

  @Test
  void 최대_레벨을_넘지_않는다() {
    GameAvatarWorldState state =
        stateService.gainExp(avatar.getId(), zoneA, Long.MAX_VALUE);

    assertThat(state.getLevel()).isEqualTo(curve.maxLevel());
    assertThat(state.getExp()).isEqualTo(curve.maxTotalExp());
  }

  @Test
  void 레벨은_세계관마다_따로다() {
    stateService.gainExp(avatar.getId(), zoneA, curve.totalExpFor(3));

    assertThat(stateService.getOrCreate(avatar.getId(), zoneA).getLevel()).isEqualTo(3);
    assertThat(stateService.getOrCreate(avatar.getId(), zoneB).getLevel()).isEqualTo(1);
  }

  @Test
  void 위치를_옮기면_저장된다() {
    stateService.moveTo(avatar.getId(), zoneA, placeIds.get("TS_TAVERN"));

    assertThat(stateService.getOrCreate(avatar.getId(), zoneA).getCurrentPlaceId())
        .isEqualTo(placeIds.get("TS_TAVERN"));
  }

  @Test
  void 다른_세계관의_장소로는_옮길_수_없다() {
    assertThatThrownBy(
        () -> stateService.moveTo(avatar.getId(), zoneA, placeIds.get("TT_TOWN")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void 존재하지_않는_장소나_0_이하_경험치는_예외() {
    assertThatThrownBy(() -> stateService.moveTo(avatar.getId(), zoneA, -1L))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> stateService.gainExp(avatar.getId(), zoneA, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}