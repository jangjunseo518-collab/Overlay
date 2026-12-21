package com.overlay.overlay.game.core.ap;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 아바타별 AP 지갑. 모든 세계관이 같이 쓴다
@Entity
@Table(name = "game_ap_wallets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameApWallet {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(nullable = false)
  private int ap;

  // 하루 지급을 마지막으로 계산한 "게임 날짜 키" (새벽 5시 기준)
  @Column(name = "last_grant_day", nullable = false)
  private LocalDate lastGrantDay;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static GameApWallet create(Long avatarId, int ap, LocalDate day) {
    GameApWallet w = new GameApWallet();
    w.avatarId = avatarId;
    w.ap = ap;
    w.lastGrantDay = day;
    w.updatedAt = LocalDateTime.now();
    return w;
  }

  // 하루 지급을 반영한다. 날짜가 뒤로 가지는 않는다
  public void grantTo(int newAp, LocalDate day) {
    this.ap = newAp;
    if (day.isAfter(this.lastGrantDay)) {
      this.lastGrantDay = day;
    }
    this.updatedAt = LocalDateTime.now();
  }

  public void change(int delta) {
    this.ap += delta;
    this.updatedAt = LocalDateTime.now();
  }
}