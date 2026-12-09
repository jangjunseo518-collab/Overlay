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

  @Test
  void progress는_단계_안에서_0에서_1사이로_커진다() {
    assertThat(AffinityLevel.progress(0)).isEqualTo(0.0);
    assertThat(AffinityLevel.progress(15)).isEqualTo(0.5);
    assertThat(AffinityLevel.progress(30)).isEqualTo(0.0);
    assertThat(AffinityLevel.progress(65)).isEqualTo(0.5);
    assertThat(AffinityLevel.progress(100)).isEqualTo(1.0);
    assertThat(AffinityLevel.progress(250)).isEqualTo(1.0);
  }

}