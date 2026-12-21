package com.overlay.overlay.game.core.content.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 장소 사이의 한 방향 이동 경로. 양방향이면 두 줄이 들어간다
@Entity
@Table(name = "game_place_links")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GamePlaceLink {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "from_place_id", nullable = false)
  private Long fromPlaceId;

  @Column(name = "to_place_id", nullable = false)
  private Long toPlaceId;

  @Column(name = "ap_cost", nullable = false)
  private int apCost;

  public static GamePlaceLink create(Long fromPlaceId, Long toPlaceId, int apCost) {
    GamePlaceLink l = new GamePlaceLink();
    l.fromPlaceId = fromPlaceId;
    l.toPlaceId = toPlaceId;
    l.apCost = apCost;
    return l;
  }
}