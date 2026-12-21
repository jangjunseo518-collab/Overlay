package com.overlay.overlay.game.core.npc;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.game.core.content.entity.NpcMobility;
import com.overlay.overlay.game.core.npc.NpcLocator.Candidate;
import com.overlay.overlay.game.core.time.GameTime;
import com.overlay.overlay.game.core.time.TimeSlot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NpcLocatorTest {

  private static final long HOME = 10L;
  private static final List<Candidate> CANDIDATES = List.of(
      new Candidate(10L, "TS_TOWN", 3),
      new Candidate(20L, "TS_TAVERN", 1),
      new Candidate(30L, "TS_PLAZA", 1));

  private GameTime time(long day, TimeSlot slot) {
    return new GameTime(day, slot, day * TimeSlot.PER_DAY + slot.ordinal());
  }

  private Long locate(String code, long day, TimeSlot slot) {
    return NpcLocator.locate(code, NpcMobility.ROAMING, HOME, CANDIDATES, time(day, slot));
  }

  @Test
  void 고정_NPC는_언제나_집에_있다() {
    for (long day = 0; day < 20; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        assertThat(NpcLocator.locate("TS_NPC_B", NpcMobility.STATIONARY, 99L, CANDIDATES,
            time(day, slot))).isEqualTo(99L);
      }
    }
  }

  @Test
  void 돌아다니는_NPC도_후보가_없으면_집에_있다() {
    assertThat(NpcLocator.locate("TS_NPC_A", NpcMobility.ROAMING, 99L, List.of(),
        time(3, TimeSlot.DAWN))).isEqualTo(99L);
  }

  @Test
  void 같은_입력은_언제나_같은_위치_골든값() {
    // 이 값이 바뀌면 모든 NPC 위치가 달라진다. 의도한 변경이 아니면 알고리즘을 되돌릴 것
    assertThat(locate("TS_NPC_A", 12, TimeSlot.NOON)).isEqualTo(20L);
    assertThat(locate("TS_NPC_A", 12, TimeSlot.NOON)).isEqualTo(20L);
  }

  @Test
  void 후보의_나열_순서는_결과에_영향이_없다() {
    List<Candidate> reversed = new ArrayList<>(CANDIDATES);
    Collections.reverse(reversed);

    for (long day = 0; day < 50; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        assertThat(NpcLocator.locate("TS_NPC_A", NpcMobility.ROAMING, HOME, reversed,
            time(day, slot))).isEqualTo(locate("TS_NPC_A", day, slot));
      }
    }
  }

  @Test
  void 결과는_항상_후보_장소_중_하나이고_가중치대로_분포한다() {
    Map<Long, Integer> count = new HashMap<>();
    for (long day = 0; day < 400; day++) {
      for (TimeSlot slot : TimeSlot.values()) {
        count.merge(locate("TS_NPC_A", day, slot), 1, Integer::sum);
      }
    }

    assertThat(count.keySet()).containsOnly(10L, 20L, 30L);
    // 가중치 3:1:1 이므로 약 60%, 20%, 20% (총 2400칸)
    assertThat(count.get(10L)).isBetween(1320, 1560);
    assertThat(count.get(20L)).isBetween(360, 600);
    assertThat(count.get(30L)).isBetween(360, 600);
  }

  @Test
  void 시간대가_바뀌면_위치도_바뀔_수_있다() {
    Set<Long> places = new HashSet<>();
    for (TimeSlot slot : TimeSlot.values()) {
      places.add(locate("TS_NPC_A", 5, slot));
    }

    assertThat(places.size()).isGreaterThan(1);
  }

  @Test
  void NPC마다_위치가_독립적으로_정해진다() {
    Set<Long> places = new HashSet<>();
    for (int i = 0; i < 10; i++) {
      places.add(locate("TS_NPC_" + i, 12, TimeSlot.NOON));
    }

    assertThat(places.size()).isGreaterThan(1);
  }
}