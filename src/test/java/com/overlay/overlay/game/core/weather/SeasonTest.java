package com.overlay.overlay.game.core.weather;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SeasonTest {

  @Test
  void 첫날은_봄이고_36일마다_계절이_바뀐다() {
    assertThat(Season.at(0)).isEqualTo(Season.SPRING);
    assertThat(Season.at(35)).isEqualTo(Season.SPRING);
    assertThat(Season.at(36)).isEqualTo(Season.SUMMER);
    assertThat(Season.at(72)).isEqualTo(Season.AUTUMN);
    assertThat(Season.at(108)).isEqualTo(Season.WINTER);
    assertThat(Season.at(143)).isEqualTo(Season.WINTER);
  }

  @Test
  void 한_해가_144일이고_다시_봄으로_돌아온다() {
    assertThat(Season.at(144)).isEqualTo(Season.SPRING);
    assertThat(Season.at(144 + 108)).isEqualTo(Season.WINTER);
  }

  @Test
  void 기준_시각_이전의_날짜도_계절이_이어진다() {
    assertThat(Season.at(-1)).isEqualTo(Season.WINTER);
    assertThat(Season.at(-144)).isEqualTo(Season.SPRING);
    assertThat(Season.at(-145)).isEqualTo(Season.WINTER);
  }
}