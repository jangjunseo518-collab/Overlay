package com.overlay.overlay.game.core.move;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 지금 장소에서 갈 수 있는 곳과 드는 AP 를 계산한다. (저장 없이 계산만 하는 순수 계산기)
 * 1) yaml 의 links 에 적은 길
 * 2) 같은 구역 안의 이웃한 단계 (숨겨진 단계는 순서에서 빠진다). 비용은 구역의 stage_move_ap
 * 같은 곳으로 가는 길이 둘이면 links 에 적은 쪽이 이긴다.
 */
public final class ExitCalculator {

  private ExitCalculator() {
  }

  public record Node(Long id, boolean hidden, Long areaId, Integer stageOrder) {

  }

  public record Link(Long toPlaceId, int apCost) {

  }

  public record Exit(Long placeId, int apCost) {

  }

  public static List<Exit> exits(Node current, List<Link> links, List<Node> areaStages,
      int stageMoveAp) {
    // 장소 id 순으로 정렬해 항상 같은 순서가 나오게 한다
    Map<Long, Integer> costs = new TreeMap<>();
    for (Link link : links) {
      costs.put(link.toPlaceId(), link.apCost());
    }

    if (current.areaId() != null && !current.hidden()) {
      List<Node> chain = areaStages.stream()
          .filter(n -> !n.hidden() && current.areaId().equals(n.areaId())
              && n.stageOrder() != null)
          .sorted(Comparator.comparingInt(Node::stageOrder))
          .toList();
      int index = -1;
      for (int i = 0; i < chain.size(); i++) {
        if (chain.get(i).id().equals(current.id())) {
          index = i;
        }
      }
      if (index >= 0) {
        if (index > 0) {
          costs.putIfAbsent(chain.get(index - 1).id(), stageMoveAp);
        }
        if (index < chain.size() - 1) {
          costs.putIfAbsent(chain.get(index + 1).id(), stageMoveAp);
        }
      }
    }

    return costs.entrySet().stream()
        .filter(e -> !e.getKey().equals(current.id()))
        .map(e -> new Exit(e.getKey(), e.getValue()))
        .toList();
  }
}