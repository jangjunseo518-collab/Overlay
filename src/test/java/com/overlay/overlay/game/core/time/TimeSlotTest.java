package com.overlay.overlay.game.core.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TimeSlotTest {

  @Test
  void 하루는_6칸이고_순서가_고정이다() {
    assertThat(TimeSlot.PER_DAY).isEqualTo(6);
    assertThat(TimeSlot.values()).containsExactly(TimeSlot.DAWN, TimeSlot.MORNING,
        TimeSlot.NOON, TimeSlot.AFTERNOON, TimeSlot.EVENING, TimeSlot.NIGHT);
  }

  @Test
  void 인덱스로_시간대를_찾는다() {
    assertThat(TimeSlot.ofIndex(0)).isEqualTo(TimeSlot.DAWN);
    assertThat(TimeSlot.ofIndex(5)).isEqualTo(TimeSlot.NIGHT);
    assertThat(TimeSlot.NOON.getLabel()).isEqualTo("낮");
  }
}