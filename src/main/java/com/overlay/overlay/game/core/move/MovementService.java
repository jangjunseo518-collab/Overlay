package com.overlay.overlay.game.core.move;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GameArea;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.repository.GameAreaRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceLinkRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 지금 장소에서 갈 수 있는 곳을 이름, 비용, 레벨 잠금과 함께 알려준다
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MovementService {

  private final GamePlaceRepository placeRepository;
  private final GamePlaceLinkRepository linkRepository;
  private final GameAreaRepository areaRepository;

  // locked: 내 레벨이 장소의 입장 레벨보다 낮으면 true
  public record ExitView(GamePlace place, int apCost, boolean locked) {

  }

  public List<ExitView> exitsFrom(GamePlace current, int level) {
    List<ExitCalculator.Link> links =
        linkRepository.findByFromPlaceIdIn(List.of(current.getId())).stream()
            .map(l -> new ExitCalculator.Link(l.getToPlaceId(), l.getApCost()))
            .toList();

    List<ExitCalculator.Node> stages = List.of();
    int stageMoveAp = 0;
    if (current.getAreaId() != null) {
      GameArea area = areaRepository.findById(current.getAreaId()).orElse(null);
      if (area != null && area.isActive()) {
        stageMoveAp = area.getStageMoveAp();
        stages = placeRepository.findByZoneId(current.getZoneId()).stream()
            .filter(p -> p.isActive() && current.getAreaId().equals(p.getAreaId()))
            .map(MovementService::node)
            .toList();
      }
    }

    List<ExitCalculator.Exit> exits =
        ExitCalculator.exits(node(current), links, stages, stageMoveAp);
    Map<Long, GamePlace> places = placeRepository
        .findAllById(exits.stream().map(ExitCalculator.Exit::placeId).toList()).stream()
        .collect(Collectors.toMap(GamePlace::getId, p -> p));

    List<ExitView> result = new ArrayList<>();
    for (ExitCalculator.Exit exit : exits) {
      GamePlace place = places.get(exit.placeId());
      if (place != null && place.isActive()) {
        result.add(new ExitView(place, exit.apCost(), place.getMinLevel() > level));
      }
    }
    return result;
  }

  private static ExitCalculator.Node node(GamePlace p) {
    return new ExitCalculator.Node(p.getId(), p.isHidden(), p.getAreaId(), p.getStageOrder());
  }
}