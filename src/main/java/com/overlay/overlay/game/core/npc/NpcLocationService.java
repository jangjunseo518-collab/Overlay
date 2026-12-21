package com.overlay.overlay.game.core.npc;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GameNpcSpot;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.repository.GameNpcRepository;
import com.overlay.overlay.game.core.content.repository.GameNpcSpotRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.time.GameTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 한 세계관의 NPC 들이 주어진 게임 시각에 어디 있는지 알려준다 (저장하지 않고 계산)
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NpcLocationService {

  private final GameNpcRepository npcRepository;
  private final GameNpcSpotRepository spotRepository;
  private final GamePlaceRepository placeRepository;

  // NPC 와 그 NPC 가 지금 있는 장소 id
  public record Presence(GameNpc npc, Long placeId) {

  }

  public List<Presence> presences(Long zoneId, GameTime time) {
    List<GameNpc> npcs = npcRepository.findByZoneId(zoneId).stream()
        .filter(GameNpc::isActive)
        .toList();
    if (npcs.isEmpty()) {
      return List.of();
    }

    List<Long> npcIds = npcs.stream().map(GameNpc::getId).toList();
    Map<Long, List<GameNpcSpot>> spotsByNpc = spotRepository.findByNpcIdIn(npcIds).stream()
        .collect(Collectors.groupingBy(GameNpcSpot::getNpcId));

    Set<Long> placeIds = new HashSet<>();
    for (GameNpc npc : npcs) {
      placeIds.add(npc.getHomePlaceId());
    }
    for (List<GameNpcSpot> spots : spotsByNpc.values()) {
      for (GameNpcSpot spot : spots) {
        placeIds.add(spot.getPlaceId());
      }
    }
    Map<Long, GamePlace> places = placeRepository.findAllById(placeIds).stream()
        .collect(Collectors.toMap(GamePlace::getId, p -> p));

    List<Presence> result = new ArrayList<>();
    for (GameNpc npc : npcs) {
      List<NpcLocator.Candidate> candidates = new ArrayList<>();
      for (GameNpcSpot spot : spotsByNpc.getOrDefault(npc.getId(), List.of())) {
        GamePlace place = places.get(spot.getPlaceId());
        if (place != null && place.isActive()) {
          candidates.add(
              new NpcLocator.Candidate(place.getId(), place.getCode(), spot.getWeight()));
        }
      }
      Long placeId = NpcLocator.locate(npc.getCode(), npc.getMobility(),
          npc.getHomePlaceId(), candidates, time);
      GamePlace at = places.get(placeId);
      if (at != null && at.isActive()) {
        result.add(new Presence(npc, placeId));
      }
    }
    return result;
  }

  // 지금 이 장소에 있는 NPC 들
  public List<GameNpc> npcsAt(Long zoneId, Long placeId, GameTime time) {
    return presences(zoneId, time).stream()
        .filter(p -> p.placeId().equals(placeId))
        .map(Presence::npc)
        .toList();
  }
}