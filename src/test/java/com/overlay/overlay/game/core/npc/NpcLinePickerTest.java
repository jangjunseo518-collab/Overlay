package com.overlay.overlay.game.core.npc;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NpcLinePickerTest {

  private static final List<String> LINES = List.of("가", "나", "다");

  @Test
  void 대사가_없으면_null() {
    assertThat(NpcLinePicker.pick(List.of(), "npc-greeting", "AS_GRON", 1L, 5L)).isNull();
    assertThat(NpcLinePicker.pick(null, "npc-greeting", "AS_GRON", 1L, 5L)).isNull();
  }

  @Test
  void 같은_입력이면_항상_같은_대사() {
    String first = NpcLinePicker.pick(LINES, "npc-greeting", "AS_GRON", 1L, 5L);
    for (int i = 0; i < 20; i++) {
      assertThat(NpcLinePicker.pick(LINES, "npc-greeting", "AS_GRON", 1L, 5L)).isEqualTo(first);
    }
  }

  @Test
  void 시간대가_바뀌면_여러_대사가_나온다() {
    Set<String> seen = new HashSet<>();
    for (long slot = 0; slot < 60; slot++) {
      seen.add(NpcLinePicker.pick(LINES, "npc-greeting", "AS_GRON", 1L, slot));
    }
    assertThat(seen).containsExactlyInAnyOrderElementsOf(LINES);
  }
}