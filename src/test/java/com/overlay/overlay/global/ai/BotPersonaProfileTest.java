package com.overlay.overlay.global.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BotPersonaProfileTest {

  @Test
  void 봇이면_한_줄_소개를_넣는다() {
    assertThat(BotPersonaProvider.targetProfileSection(1007L))
        .contains("[상대 캐릭터]")
        .contains("노엘")
        .contains("남성");
  }

  @Test
  void 봇이_아니면_섹션을_통째로_생략한다() {
    assertThat(BotPersonaProvider.targetProfileSection(5L)).isEmpty();
  }

  @Test
  void 모든_봇에_한_줄_소개가_있다() {
    for (long id = 1000L; id <= 1007L; id++) {
      assertThat(BotPersonaTexts.getProfileLine(id)).isNotBlank();
    }
  }
}