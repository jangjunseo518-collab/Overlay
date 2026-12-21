package com.overlay.overlay.game.core.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SeasonRemapCodecTest {

  @Test
  void 문자열로_바꾸고_다시_읽어도_같다() {
    Map<Season, Season> remap = new EnumMap<>(Season.class);
    remap.put(Season.WINTER, Season.SUMMER);
    remap.put(Season.SPRING, Season.AUTUMN);

    String text = SeasonRemapCodec.format(remap);

    assertThat(text).isEqualTo("SPRING:AUTUMN,WINTER:SUMMER");
    assertThat(SeasonRemapCodec.parse(text)).isEqualTo(remap);
  }

  @Test
  void 비어_있으면_바꿔_보기가_없다() {
    assertThat(SeasonRemapCodec.parse("")).isEmpty();
    assertThat(SeasonRemapCodec.parse(null)).isEmpty();
  }

  @Test
  void 형식이_잘못되면_예외() {
    assertThatThrownBy(() -> SeasonRemapCodec.parse("WINTER"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}