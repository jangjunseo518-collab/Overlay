package com.overlay.overlay.game.core.content.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// NPC 가 하는 한 줄 대사
@Entity
@Table(name = "game_npc_lines")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameNpcLine {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "npc_id", nullable = false)
  private Long npcId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private NpcLineKind kind;

  @Column(nullable = false, length = 300)
  private String text;

  public static GameNpcLine create(Long npcId, NpcLineKind kind, String text) {
    GameNpcLine l = new GameNpcLine();
    l.npcId = npcId;
    l.kind = kind;
    l.text = text;
    return l;
  }
}