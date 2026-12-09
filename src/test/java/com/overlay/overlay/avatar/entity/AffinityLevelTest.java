package com.overlay.overlay.avatar.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AffinityLevelTest {

  @Test
  void 점수에_따라_단계가_나뉜다() {
    assertThat(AffinityLevel.of(0)).isEqualTo(AffinityLevel.STRANGER);
    assertThat(AffinityLevel.of(29)).isEqualTo(AffinityLevel.STRANGER);
    assertThat(AffinityLevel.of(30)).isEqualTo(AffinityLevel.ACQUAINTANCE);
    assertThat(AffinityLevel.of(59)).isEqualTo(AffinityLevel.ACQUAINTANCE);
    assertThat(AffinityLevel.of(60)).isEqualTo(AffinityLevel.CLOSE);
    assertThat(AffinityLevel.of(100)).isEqualTo(AffinityLevel.CLOSE);
  }

  @Test
  void progress는_현재_단계_구간_안에서_0에서_1까지_커진다() {
    assertThat(AffinityLevel.progress(0)).isEqualTo(0.0);
    assertThat(AffinityLevel.progress(15)).isEqualTo(0.5);
    assertThat(AffinityLevel.progress(30)).isEqualTo(0.0);
    assertThat(AffinityLevel.progress(45)).isEqualTo(0.5);
    assertThat(AffinityLevel.progress(60)).isEqualTo(0.0);
    assertThat(AffinityLevel.progress(80)).isEqualTo(0.5);
    assertThat(AffinityLevel.progress(100)).isEqualTo(1.0);
    assertThat(AffinityLevel.progress(250)).isEqualTo(1.0);
  }
}