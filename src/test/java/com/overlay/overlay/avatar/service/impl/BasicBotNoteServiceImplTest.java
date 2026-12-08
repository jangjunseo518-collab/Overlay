package com.overlay.overlay.avatar.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.dto.response.BotNoteResponse;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotNoteRepository;
import com.overlay.overlay.avatar.service.BotNoteService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class BasicBotNoteServiceImplTest extends IntegrationTestSupport {
  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT_ID = 1000L;   // 시드된 봇(다온)

  @Autowired BotNoteService botNoteService;
  @Autowired BotNoteRepository noteRepository;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  User user;
  Avatar mine;
  Avatar otherHuman;

  @BeforeEach
  void setUp() {
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    user = saveUser();
    mine = avatarRepository.save(Avatar.builder()
        .user(user).world(world).name("여행자").bio("소개").build());
    otherHuman = avatarRepository.save(Avatar.builder()
        .user(saveUser()).world(world).name("다른사람").bio("소개").build());
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("n" + n + "@test.com")
        .password("pw")
        .nickname("n" + n)
        .build());
  }

  @Test
  void 쓰기_전에는_빈_응답을_돌려준다() {
    BotNoteResponse r = botNoteService.get(user.getId(), mine.getId(), BOT_ID);

    assertThat(r.botAvatarId()).isEqualTo(BOT_ID);
    assertThat(r.note()).isNull();
    assertThat(r.publicAllowed()).isFalse();
  }

  @Test
  void 저장하면_다시_읽을_수_있다() {
    botNoteService.save(user.getId(), mine.getId(), BOT_ID, "마법을 배우는 중이에요", true);

    BotNoteResponse r = botNoteService.get(user.getId(), mine.getId(), BOT_ID);

    assertThat(r.note()).isEqualTo("마법을 배우는 중이에요");
    assertThat(r.publicAllowed()).isTrue();
  }

  @Test
  void 같은_봇에게_다시_저장하면_새로_만들지_않고_고친다() {
    botNoteService.save(user.getId(), mine.getId(), BOT_ID, "처음", false);
    botNoteService.save(user.getId(), mine.getId(), BOT_ID, "고친 내용", true);

    assertThat(noteRepository.count()).isEqualTo(1);
    BotNoteResponse r = botNoteService.get(user.getId(), mine.getId(), BOT_ID);
    assertThat(r.note()).isEqualTo("고친 내용");
    assertThat(r.publicAllowed()).isTrue();
  }

  @Test
  void 줄바꿈과_연속_공백은_한_칸으로_정리한다() {
    botNoteService.save(user.getId(), mine.getId(), BOT_ID, "  안녕\n\n  하세요   반가워요 ", false);

    assertThat(botNoteService.get(user.getId(), mine.getId(), BOT_ID).note())
        .isEqualTo("안녕 하세요 반가워요");
  }

  @Test
  void 지우면_빈_응답으로_돌아간다() {
    botNoteService.save(user.getId(), mine.getId(), BOT_ID, "내용", false);

    botNoteService.delete(user.getId(), mine.getId(), BOT_ID);

    assertThat(botNoteService.get(user.getId(), mine.getId(), BOT_ID).note()).isNull();
  }

  @Test
  void 없는_소개를_지워도_에러가_나지_않는다() {
    botNoteService.delete(user.getId(), mine.getId(), BOT_ID);
  }

  @Test
  void 남의_캐릭터로는_읽고_쓰고_지울_수_없다() {
    Long other = userRepository.save(User.builder()
        .email("x" + COUNTER.incrementAndGet() + "@test.com")
        .password("pw").nickname("x" + COUNTER.get()).build()).getId();

    assertForbidden(() -> botNoteService.get(other, mine.getId(), BOT_ID));
    assertForbidden(() -> botNoteService.save(other, mine.getId(), BOT_ID, "내용", false));
    assertForbidden(() -> botNoteService.delete(other, mine.getId(), BOT_ID));
  }

  @Test
  void 봇이_아닌_캐릭터에게는_남길_수_없다() {
    assertThatThrownBy(() ->
        botNoteService.save(user.getId(), mine.getId(), otherHuman.getId(), "내용", false))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.BOT_NOTE_INVALID_TARGET);
  }

  @Test
  void 없는_캐릭터면_404용_예외를_던진다() {
    assertThatThrownBy(() -> botNoteService.get(user.getId(), 999_999_999L, BOT_ID))
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.AVATAR_NOT_FOUND);
  }

  private void assertForbidden(Runnable action) {
    assertThatThrownBy(action::run)
        .isInstanceOf(CustomException.class)
        .extracting(e -> ((CustomException) e).getErrorCode())
        .isEqualTo(ErrorCode.AVATAR_FORBIDDEN);
  }
}