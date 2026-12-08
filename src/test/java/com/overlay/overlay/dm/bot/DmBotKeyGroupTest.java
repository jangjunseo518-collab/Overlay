package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class DmBotKeyGroupTest {

  @Test
  void 같은_키를_쓰는_봇끼리_같은_그룹이다() {
    assertThat(DmBotKeyGroup.of(1000L)).isEqualTo(DmBotKeyGroup.of(1003L));   // 다온, 그론
    assertThat(DmBotKeyGroup.of(1002L)).isEqualTo(DmBotKeyGroup.of(1004L));   // 멜로, 리안
    assertThat(DmBotKeyGroup.of(1001L)).isEqualTo(DmBotKeyGroup.of(1005L));   // 녹스, 피오
    assertThat(DmBotKeyGroup.of(1006L)).isEqualTo(DmBotKeyGroup.of(1007L));   // 벨루가르, 노엘
  }

  @Test
  void 다른_키를_쓰는_봇은_다른_그룹이다() {
    assertThat(DmBotKeyGroup.of(1000L))
        .isNotEqualTo(DmBotKeyGroup.of(1001L))
        .isNotEqualTo(DmBotKeyGroup.of(1002L))
        .isNotEqualTo(DmBotKeyGroup.of(1006L));
  }

  @Test
  void 봇이_아니면_예외가_난다() {
    assertThatThrownBy(() -> DmBotKeyGroup.of(5L)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> DmBotKeyGroup.of(null)).isInstanceOf(IllegalArgumentException.class);
  }
}