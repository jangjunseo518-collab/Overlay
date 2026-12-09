package com.overlay.overlay.global.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.avatar.entity.AffinityLevel;
import org.junit.jupiter.api.Test;

class AffinityPromptsTest {

  @Test
  void 낯선_사이나_모르면_관계_지침을_넣지_않는다() {
    assertThat(AffinityPrompts.guide(AffinityLevel.STRANGER)).isEmpty();
    assertThat(AffinityPrompts.guide(null)).isEmpty();
  }

  @Test
  void 아는_사이는_얼굴을_아는_사이로_대하게_한다() {
    String guide = AffinityPrompts.guide(AffinityLevel.ACQUAINTANCE);

    assertThat(guide).contains("[상대와의 관계]", "얼굴을 아는 사이", "캐릭터 설정을 그대로 유지");
  }

  @Test
  void 친한_사이도_캐릭터_설정을_벗어나지_않게_한다() {
    String guide = AffinityPrompts.guide(AffinityLevel.CLOSE);

    assertThat(guide).contains("[상대와의 관계]", "친한 사이", "캐릭터 설정을 벗어나지");
  }
}