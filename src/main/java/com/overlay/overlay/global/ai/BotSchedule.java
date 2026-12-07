package com.overlay.overlay.global.ai;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "bot_schedules")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BotSchedule {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "bot_avatar_id", nullable = false)
  private Long botAvatarId;

  @Column(name = "scheduled_date", nullable = false)
  private LocalDate scheduledDate;

  @Column(name = "scheduled_time", nullable = false)
  private LocalDateTime scheduledTime;

  @Column(nullable = false)
  private boolean executed;

  @Column(nullable = false)
  private boolean waiting;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private BotScheduleType type;

  @Builder
  public BotSchedule(Long botAvatarId, LocalDate scheduledDate, LocalDateTime scheduledTime, BotScheduleType type) {
    this.botAvatarId = botAvatarId;
    this.scheduledDate = scheduledDate;
    this.scheduledTime = scheduledTime;
    this.executed = false;
    this.createdAt = LocalDateTime.now();
    this.type = type;
  }

//  public void markExecuted() {
//    this.executed = true;
//  }
}