package com.overlay.overlay.game.core.ap;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// AP 가 변할 때마다 한 줄씩 남기는 내역
@Entity
@Table(name = "game_ap_ledger")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameApLedger {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(nullable = false)
  private int delta;

  @Column(name = "balance_after", nullable = false)
  private int balanceAfter;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 40)
  private ApReason reason;

  // 어떤 퀘스트, 어떤 단계였는지 같은 참고 정보 (없을 수 있다)
  @Column(length = 100)
  private String ref;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public static GameApLedger create(Long avatarId, int delta, int balanceAfter,
      ApReason reason, String ref) {
    GameApLedger l = new GameApLedger();
    l.avatarId = avatarId;
    l.delta = delta;
    l.balanceAfter = balanceAfter;
    l.reason = reason;
    l.ref = ref;
    l.createdAt = LocalDateTime.now();
    return l;
  }
}