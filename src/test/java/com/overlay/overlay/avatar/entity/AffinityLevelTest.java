package com.overlay.overlay.avatar.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AffinityLevelTest {

  @Test
  void 점수에_따라_단계가_나뉜다() {
    assertThat(AffinityLevel.of(0)).isEqualTo(AffinityLevel.STRANGER);
    assertThat(AffinityLevel.of(29)).isEqualTo(AffinityLevel.STRANGER);
    assertThat(AffinityLevel.of(30)).isEqualTo(AffinityLevel.ACQUAINTANCE);
    assertThat(AffinityLevel.of(99)).isEqualTo(AffinityLevel.ACQUAINTANCE);
    assertThat(AffinityLevel.of(100)).isEqualTo(AffinityLevel.CLOSE);
  }
}