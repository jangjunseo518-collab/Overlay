package com.overlay.overlay.game.core.npc;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GameNpcLine;
import com.overlay.overlay.game.core.content.entity.NpcLineKind;
import com.overlay.overlay.game.core.content.repository.GameNpcLineRepository;
import com.overlay.overlay.game.core.time.GameTime;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// NPC 가 하는 말을 골라 준다 (저장된 대사 중에서 계산으로 고르고, 따로 저장하지 않는다)
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NpcLineService {

  private final GameNpcLineRepository lineRepository;

  /** NPC id -> 지금 건넬 인사말. 인사말이 없는 NPC 는 들어 있지 않다 */
  public Map<Long, String> greetings(Collection<GameNpc> npcs, Long avatarId, GameTime time) {
    if (npcs.isEmpty()) {
      return Map.of();
    }
    List<Long> npcIds = npcs.stream().map(GameNpc::getId).toList();
    Map<Long, List<String>> byNpc = lineRepository.findByNpcIdInOrderByIdAsc(npcIds).stream()
        .filter(l -> l.getKind() == NpcLineKind.GREETING)
        .collect(Collectors.groupingBy(GameNpcLine::getNpcId,
            Collectors.mapping(GameNpcLine::getText, Collectors.toList())));

    Map<Long, String> result = new HashMap<>();
    for (GameNpc npc : npcs) {
      String line = NpcLinePicker.pick(byNpc.get(npc.getId()),
          "npc-greeting", npc.getCode(), avatarId, time.slotIndex());
      if (line != null) {
        result.put(npc.getId(), line);
      }
    }
    return result;
  }

  private static final String DEFAULT_BUSY_LINE = "지금은 바빠서 이야기하기 어렵네요. 나중에 다시 와 주세요.";

  /** 바쁘다고 둘러대는 말. 같은 시각이면 같은 말이고, 대사가 없으면 기본 문구 */
  public String busyLine(GameNpc npc, Long avatarId, Instant now) {
    List<String> lines = lineRepository.findByNpcIdInOrderByIdAsc(List.of(npc.getId())).stream()
        .filter(l -> l.getKind() == NpcLineKind.BUSY)
        .map(GameNpcLine::getText)
        .toList();
    String line = NpcLinePicker.pick(lines, "npc-busy", npc.getCode(), avatarId,
        now.toEpochMilli());
    return line != null ? line : DEFAULT_BUSY_LINE;
  }
}