package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DmBotAwayMessagesTest {

  @Test
  void 봇_8마리_모두_공통과_다른_전용_문구가_있다() {
    for (long id = 1000; id <= 1007; id++) {
      assertThat(DmBotAwayMessages.forBot(id))
          .as("botId=%d", id)
          .isNotEmpty()
          .isNotEqualTo(DmBotAwayMessages.forBot(5L));
    }
  }

  @Test
  void 봇마다_문구가_다르다() {
    assertThat(DmBotAwayMessages.forBot(1000L)).isNotEqualTo(DmBotAwayMessages.forBot(1003L));
    assertThat(DmBotAwayMessages.forBot(1006L)).isNotEqualTo(DmBotAwayMessages.forBot(1007L));
  }

  @Test
  void 봇이_아니거나_null이면_공통_문구를_쓴다() {
    assertThat(DmBotAwayMessages.forBot(5L)).isNotEmpty();
    assertThat(DmBotAwayMessages.forBot(null)).isEqualTo(DmBotAwayMessages.forBot(5L));
  }

  @Test
  void 랜덤_문구는_해당_봇의_목록_안에서_나온다() {
    for (int i = 0; i < 20; i++) {
      assertThat(DmBotAwayMessages.forBot(1003L)).contains(DmBotAwayMessages.random(1003L));
    }
  }

  @Test
  void 모든_문구는_비어_있지_않고_메시지_길이_제한_안이다() {
    for (long id = 1000; id <= 1007; id++) {
      assertThat(DmBotAwayMessages.forBot(id))
          .allSatisfy(m -> assertThat(m).isNotBlank().hasSizeLessThanOrEqualTo(1000));
    }
  }
}