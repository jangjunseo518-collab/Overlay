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

// 돌아다니는 NPC 가 있을 수 있는 장소와 가중치
@Entity
@Table(name = "game_npc_spots")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameNpcSpot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "npc_id", nullable = false)
  private Long npcId;

  @Column(name = "place_id", nullable = false)
  private Long placeId;

  @Column(nullable = false)
  private int weight;

  public static GameNpcSpot create(Long npcId, Long placeId, int weight) {
    GameNpcSpot s = new GameNpcSpot();
    s.npcId = npcId;
    s.placeId = placeId;
    s.weight = weight;
    return s;
  }
}