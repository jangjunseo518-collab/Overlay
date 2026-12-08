package com.overlay.overlay.dm.bot;

import static org.junit.jupiter.api.Assertions.*;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.dm.entity.DmMessage;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DmBotPromptBuilderTest {

  private static final Long BOT = 1000L;
  private static final Long HUMAN = 2000L;

  private DmMessage msg(long id, Long sender, String content) {
    DmMessage m = DmMessage.create(1L, sender, content);
    ReflectionTestUtils.setField(m, "id", id);
    return m;
  }

  @Test
  void 봇의_마지막_답장_이후_메시지는_답하지_않은_메시지로_묶인다() {
    List<DmMessage> history = List.of(
        msg(1, HUMAN, "첫 질문"),
        msg(2, BOT, "첫 답장"),
        msg(3, HUMAN, "두번째 질문"),
        msg(4, HUMAN, "세번째 질문"));

    String prompt = DmBotPromptBuilder.build(
        "[캐릭터: 테스트]", null, "여행자", BOT, history, 2L);

    assertThat(prompt).contains("[캐릭터: 테스트]");
    assertThat(prompt).contains("[답하지 않은 상대의 메시지 2개]");

    int pendingStart = prompt.indexOf("[답하지 않은 상대의 메시지");
    String past = prompt.substring(0, pendingStart);
    String pending = prompt.substring(pendingStart);
    assertThat(past).contains("상대: 첫 질문").contains("나: 첫 답장");
    assertThat(pending).contains("두번째 질문").contains("세번째 질문");
    assertThat(pending).doesNotContain("첫 질문");
  }

  @Test
  void 이전_대화가_없으면_없음으로_표시한다() {
    List<DmMessage> history = List.of(msg(1, HUMAN, "안녕"));

    String prompt = DmBotPromptBuilder.build(
        "[캐릭터: 테스트]", null, "여행자", BOT, history, 0L);

    assertThat(prompt).contains("[이전 대화]\n(없음)");
    assertThat(prompt).contains("[답하지 않은 상대의 메시지 1개]");
  }

  @Test
  void 세계관_설정이_있으면_프롬프트에_들어간다() {
    List<DmMessage> history = List.of(msg(1, HUMAN, "안녕"));

    String prompt = DmBotPromptBuilder.build(
        "[캐릭터: 테스트]", "마을 장소: 텃밭, 광장", "여행자", BOT, history, 0L);

    assertThat(prompt).contains("[세계관 설정]", "마을 장소: 텃밭, 광장", "나열하지 마세요");
  }

  @Test
  void 세계관_설정이_없으면_섹션을_넣지_않는다() {
    List<DmMessage> history = List.of(msg(1, HUMAN, "안녕"));

    String nullLore = DmBotPromptBuilder.build("[캐릭터: 테스트]", null, "여행자", BOT, history, 0L);
    String blankLore = DmBotPromptBuilder.build("[캐릭터: 테스트]", "  ", "여행자", BOT, history, 0L);

    assertThat(nullLore).doesNotContain("[세계관 설정]");
    assertThat(blankLore).doesNotContain("[세계관 설정]");
  }

}