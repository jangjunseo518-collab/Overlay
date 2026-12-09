package com.overlay.overlay.global.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import static org.assertj.core.api.Assertions.within;
import com.overlay.overlay.avatar.entity.BotNote;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotNoteRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.repository.PostRepository;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BotCommentServiceNoteTest {

  private static final Long USER_AVATAR = 5L;
  private static final Long BOT = 1000L;

  private final BotNoteRepository noteRepository = mock(BotNoteRepository.class);

  private final BotCommentService service = new BotCommentService(
      mock(AvatarRepository.class),
      mock(PostRepository.class),
      mock(CommentRepository.class),
      new BotPersonaProvider(Map.of()),
      noteRepository, mock(AffinityService.class));

  private BotNote note(String text, boolean publicAllowed) {
    BotNote note = mock(BotNote.class);
    when(note.getNote()).thenReturn(text);
    when(note.isPublicAllowed()).thenReturn(publicAllowed);
    return note;
  }

  @Test
  void 공개를_허용한_소개글만_공개_댓글에_쓴다() {
    BotNote saved = note("고양이를 키워요", true);
    when(noteRepository.findByAvatarIdAndBotAvatarId(USER_AVATAR, BOT))
        .thenReturn(Optional.of(saved));

    assertThat(service.findPublicNote(USER_AVATAR, BOT)).isEqualTo("고양이를 키워요");
  }

  @Test
  void 공개를_허용하지_않은_소개글은_쓰지_않는다() {
    BotNote saved = note("고양이를 키워요", false);
    when(noteRepository.findByAvatarIdAndBotAvatarId(USER_AVATAR, BOT))
        .thenReturn(Optional.of(saved));

    assertThat(service.findPublicNote(USER_AVATAR, BOT)).isNull();
  }

  @Test
  void 소개글이_없으면_null이다() {
    when(noteRepository.findByAvatarIdAndBotAvatarId(USER_AVATAR, BOT))
        .thenReturn(Optional.empty());

    assertThat(service.findPublicNote(USER_AVATAR, BOT)).isNull();
  }

  @Test
  void 호감도가_높을수록_소개글을_떠올릴_확률이_조금씩_높아진다() {
    assertThat(BotCommentService.noteUseRate(0)).isCloseTo(0.20, within(1e-9));
    assertThat(BotCommentService.noteUseRate(30)).isCloseTo(0.35, within(1e-9));
    assertThat(BotCommentService.noteUseRate(60)).isCloseTo(0.50, within(1e-9));
    assertThat(BotCommentService.noteUseRate(100)).isCloseTo(0.70, within(1e-9));

    // 10점 안에서는 같고, 10점을 넘을 때마다 오르며, 100점 위로는 오르지 않는다
    assertThat(BotCommentService.noteUseRate(9)).isEqualTo(BotCommentService.noteUseRate(0));
    assertThat(BotCommentService.noteUseRate(10)).isGreaterThan(BotCommentService.noteUseRate(9));
    assertThat(BotCommentService.noteUseRate(500)).isEqualTo(BotCommentService.noteUseRate(100));
  }

}