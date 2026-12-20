package com.overlay.overlay.game.core.random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SeededRandomTest {

  @Test
  void 같은_입력이면_같은_시드가_나온다() {
    assertThat(SeededRandom.seed("npc", 1003L, 12L, "NOON"))
        .isEqualTo(SeededRandom.seed("npc", 1003L, 12L, "NOON"));
  }

  @Test
  void 입력_순서가_다르면_시드도_다르다() {
    assertThat(SeededRandom.seed("a", "b")).isNotEqualTo(SeededRandom.seed("b", "a"));
  }

  @Test
  void 입력_경계가_다르면_시드도_다르다() {
    assertThat(SeededRandom.seed("ab", "c")).isNotEqualTo(SeededRandom.seed("a", "bc"));
  }

  @Test
  void 골든_값_알고리즘이_바뀌면_모든_NPC_위치와_날씨가_바뀐다() {
    // 이 값이 깨지면 SeededRandom 구현이 바뀐 것이다. 의도한 변경이 아니면 되돌릴 것.
    assertThat(SeededRandom.seed("overlay")).isEqualTo(-5425925900126102195L);
    assertThat(SeededRandom.seed("npc", 1003L, 12L, "NOON")).isEqualTo(7411540614041135753L);
    assertThat(SeededRandom.of("npc", 1003L, 12L, "NOON").nextInt(1000)).isEqualTo(38);
  }

  @Test
  void 입력이_없거나_null이면_거부한다() {
    assertThatThrownBy(SeededRandom::seed).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> SeededRandom.seed("a", null))
        .isInstanceOf(IllegalArgumentException.class);
  }
}