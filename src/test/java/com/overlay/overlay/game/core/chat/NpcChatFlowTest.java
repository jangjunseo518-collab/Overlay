package com.overlay.overlay.game.core.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.bot.DmBotQuotaService;
import com.overlay.overlay.game.core.content.load.ContentParser;
import com.overlay.overlay.game.core.content.load.ContentSet;
import com.overlay.overlay.game.core.content.load.ContentSyncService;
import com.overlay.overlay.game.core.content.load.ContentValidator;
import com.overlay.overlay.game.core.content.load.ContentYamlReader;
import com.overlay.overlay.game.core.scene.SceneService;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

// Gemini 호출과 Gemini 한도 장치는 가짜로 바꾸고, 그 사이의 흐름(횟수, 기록, 바쁨)을 확인한다
@TestPropertySource(properties = "game.enabled=true")
@Transactional
class NpcChatFlowTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Instant NOW = Instant.parse("2027-03-10T09:30:00Z");
  private static final List<String> BUSY_LINES = List.of("바쁘다.", "나중에 와라.");

  private static final String YAML = """
      zone: {code: TF, name: 대화 흐름, start_place: TF_TOWN}
      places:
        - {code: TF_TOWN, name: 마을, kind: TOWN, description: 작은 마을}
        - {code: TF_INN, name: 여관, kind: BUILDING, description: 아늑한 여관}
      links:
        - {from: TF_TOWN, to: TF_INN}
      npcs:
        - code: TF_GRON
          name: 그론
          avatar_id: 1003
          home: TF_TOWN
          mobility: STATIONARY
          description: 길드장
          farewell: 가 봐.
          busy_lines: ["바쁘다.", "나중에 와라."]
      """;

  @MockitoBean BotPersonaProvider botPersonaProvider;
  @MockitoBean DmBotQuotaService quotaService;

  @Autowired NpcChatService chatService;
  @Autowired ChatPolicy policy;
  @Autowired SceneService sceneService;
  @Autowired ContentSyncService syncService;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  User owner;
  Avatar avatar;

  @BeforeEach
  void setUp() {
    owner = saveUser();
    World world = worldRepository.save(World.builder()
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

    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(YAML));
    assertThat(parser.errors()).isEmpty();
    ContentSet set = parser.build();
    assertThat(ContentValidator.validate(set)).isEmpty();
    syncService.sync(set);

    when(quotaService.tryAcquire(any(), any())).thenReturn(DmBotQuotaService.Result.OK);
    when(botPersonaProvider.generate(eq(1003L), anyString())).thenReturn("어서 오게.");

    // 시작 장소(마을)에 서게 한다
    sceneService.scene(owner.getId(), avatar.getId(), "TF", NOW);
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("flow" + n + "@test.com")
        .password("pw")
        .nickname("flow" + n)
        .build());
  }

  private NpcChatService.ChatReply send(String message) {
    return chatService.send(owner.getId(), avatar.getId(), "TF", "TF_GRON", message, NOW);
  }

  private NpcChatService.ChatState state() {
    return chatService.state(owner.getId(), avatar.getId(), "TF", "TF_GRON", NOW);
  }

  private void assertError(ThrowingCallable call, ErrorCode code) {
    assertThatThrownBy(call).isInstanceOfSatisfying(CustomException.class,
        e -> assertThat(e.getErrorCode()).isEqualTo(code));
  }

  @Test
  void 말을_걸면_NPC가_대답하고_횟수가_줄고_기록이_남는다() {
    NpcChatService.ChatReply reply = send("안녕하세요");

    assertThat(reply.result()).isEqualTo("REPLY");
    assertThat(reply.reply()).isEqualTo("어서 오게.");
    assertThat(reply.status().remaining()).isEqualTo(policy.limit() - 1);

    NpcChatService.ChatState state = state();
    assertThat(state.history()).extracting(NpcChatService.HistoryLine::role)
        .containsExactly("USER", "NPC");
    assertThat(state.history()).extracting(NpcChatService.HistoryLine::text)
        .containsExactly("안녕하세요", "어서 오게.");
    assertThat(state.status().remaining()).isEqualTo(policy.limit() - 1);
  }

  @Test
  void 횟수를_다_쓰면_바쁘다고_둘러대고_Gemini를_부르지_않는다() {
    for (int i = 0; i < policy.limit(); i++) {
      assertThat(send("안녕").result()).isEqualTo("REPLY");
    }

    NpcChatService.ChatReply over = send("또 왔어요");

    assertThat(over.result()).isEqualTo("BUSY");
    assertThat(over.reply()).isIn(BUSY_LINES);
    assertThat(over.farewell()).isEqualTo("가 봐.");
    assertThat(over.status().remaining()).isZero();
    verify(botPersonaProvider, times(policy.limit())).generate(eq(1003L), anyString());
  }

  @Test
  void Gemini가_실패하면_바쁘다고_하고_횟수는_차감되지_않는다() {
    when(botPersonaProvider.generate(eq(1003L), anyString()))
        .thenThrow(new IllegalStateException("Gemini 오류"));

    NpcChatService.ChatReply reply = send("안녕");

    assertThat(reply.result()).isEqualTo("BUSY");
    assertThat(reply.status().remaining()).isEqualTo(policy.limit());
    assertThat(state().history()).isEmpty();
  }

  @Test
  void Gemini_한도에_걸리면_호출하지_않고_횟수를_돌려준다() {
    when(quotaService.tryAcquire(any(), any())).thenReturn(DmBotQuotaService.Result.KEY_LIMIT);

    NpcChatService.ChatReply reply = send("안녕");

    assertThat(reply.result()).isEqualTo("BUSY");
    assertThat(reply.status().remaining()).isEqualTo(policy.limit());
    verify(botPersonaProvider, never()).generate(any(), anyString());
  }

  @Test
  void 빈_메시지나_너무_긴_메시지는_오류() {
    assertError(() -> send("   "), ErrorCode.GAME_CHAT_MESSAGE_INVALID);
    assertError(() -> send(null), ErrorCode.GAME_CHAT_MESSAGE_INVALID);
    assertError(() -> send("가".repeat(policy.maxMessageLength() + 1)),
        ErrorCode.GAME_CHAT_MESSAGE_INVALID);
  }

  @Test
  void 다른_장소로_옮기면_그_NPC와_말할_수_없다() {
    sceneService.move(owner.getId(), avatar.getId(), "TF", "TF_INN", NOW);

    assertError(() -> send("안녕"), ErrorCode.GAME_NPC_NOT_HERE);
    assertError(() -> state(), ErrorCode.GAME_NPC_NOT_HERE);
  }

  @Test
  void 없는_NPC나_없는_세계관은_오류() {
    assertError(() -> chatService.send(owner.getId(), avatar.getId(), "TF", "TF_NONE", "안녕", NOW),
        ErrorCode.GAME_NPC_NOT_FOUND);
    assertError(() -> chatService.send(owner.getId(), avatar.getId(), "XX", "TF_GRON", "안녕", NOW),
        ErrorCode.GAME_ZONE_NOT_FOUND);
  }

  @Test
  void 남의_아바타로는_대화할_수_없다() {
    User other = saveUser();

    assertError(() -> chatService.send(other.getId(), avatar.getId(), "TF", "TF_GRON", "안녕", NOW),
        ErrorCode.AVATAR_FORBIDDEN);
  }
}