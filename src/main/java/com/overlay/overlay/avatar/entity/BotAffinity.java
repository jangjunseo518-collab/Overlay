package com.overlay.overlay.avatar.entity;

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

// 내 캐릭터와 봇 한 쌍의 호감도
@Entity
@Table(name = "bot_affinities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BotAffinity {

  public static final int DAILY_CAP = 10;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "avatar_id", nullable = false)
  private Long avatarId;

  @Column(name = "bot_avatar_id", nullable = false)
  private Long botAvatarId;

  @Column(nullable = false)
  private int score;

  @Column(name = "today_gained", nullable = false)
  private int todayGained;

  @Column(name = "gained_date", nullable = false)
  private LocalDate gainedDate;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Column(name = "last_mentioned_at")
  private LocalDateTime lastMentionedAt;

  // 오늘 더 받을 수 있는 점수 (날짜가 바뀌었으면 하루치 전부)
  public int remainingToday(LocalDate today) {
    int used = gainedDate.equals(today) ? todayGained : 0;
    return Math.max(0, DAILY_CAP - used);
  }

  public void add(int points, LocalDate today, LocalDateTime now) {
    if (!gainedDate.equals(today)) {
      gainedDate = today;
      todayGained = 0;
    }
    score += points;
    todayGained += points;
    updatedAt = now;
  }

  // 하루 한도에 포함되지 않는 보너스. 점수만 더하고 오늘 받은 점수는 늘리지 않는다
  public void addBonus(int points, LocalDateTime now) {
    score += points;
    updatedAt = now;
  }

  // 봇이 자기 글에서 이 사람을 언급했다고 기록한다 (한동안 다시 언급하지 않기 위해)
  public void markMentioned(LocalDateTime now) {
    this.lastMentionedAt = now;
  }

}