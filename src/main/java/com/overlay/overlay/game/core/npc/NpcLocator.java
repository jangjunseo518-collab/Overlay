package com.overlay.overlay.game.core.npc;

import com.overlay.overlay.game.core.content.entity.NpcMobility;
import com.overlay.overlay.game.core.random.SeededRandom;
import com.overlay.overlay.game.core.random.WeightedPicker;
import com.overlay.overlay.game.core.time.GameTime;
import java.util.Comparator;
import java.util.List;

/**
 * NPC 가 지금 어느 장소에 있는지 계산한다. 아무것도 저장하지 않고, 같은 입력이면 항상 같은 결과다.
 * 그래서 모든 유저가 같은 NPC 위치를 보고, 서버가 재시작되거나 잠들어도 위치가 바뀌지 않는다.
 *
 * 규칙: 고정(STATIONARY) NPC 는 언제나 home. 돌아다니는(ROAMING) NPC 는 시간대(50분)마다
 * 후보 장소 중에서 가중치대로 하나를 고른다. 후보가 없으면 home.
 *
 * 주의: 시드 구성(npc-location, NPC code, 게임 일자, 시간대)과 후보 정렬 기준(장소 code)을 바꾸면
 * 모든 NPC 위치가 한꺼번에 달라진다. 골든 값 테스트가 깨지면 바꾸지 말 것.
 */
public final class NpcLocator {

  // 후보 장소. placeCode 는 정렬 기준이다 (DB id 는 환경마다 달라서 쓰지 않는다)
  public record Candidate(Long placeId, String placeCode, int weight) {

  }

  private NpcLocator() {
  }

  public static Long locate(String npcCode, NpcMobility mobility, Long homePlaceId,
      List<Candidate> candidates, GameTime time) {
    if (mobility != NpcMobility.ROAMING || candidates.isEmpty()) {
      return homePlaceId;
    }
    List<Candidate> sorted = candidates.stream()
        .sorted(Comparator.comparing(Candidate::placeCode))
        .toList();
    Candidate picked = WeightedPicker.pick(sorted, c -> c.weight(),
        SeededRandom.of("npc-location", npcCode, time.dayIndex(), time.slot().name()));
    return picked.placeId();
  }
}