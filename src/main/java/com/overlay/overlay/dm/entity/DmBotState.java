package com.overlay.overlay.dm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 봇과의 DM 방 하나당 하나. 답장 예약과 "10분 구간" 답장 횟수를 관리한다
@Entity
@Table(name = "dm_bot_states")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DmBotState {

  @Id
  @Column(name = "conversation_id")
  private Long conversationId;

  @Column(name = "bot_avatar_id", nullable = false)
  private Long botAvatarId;

  @Column(name = "reply_due_at")
  private LocalDateTime replyDueAt;

  @Column(name = "window_started_at")
  private LocalDateTime windowStartedAt;

  @Column(name = "reply_attempts", nullable = false)
  private int replyAttempts;

  @Column(name = "window_reply_count", nullable = false)
  private int windowReplyCount;

  @Column(name = "window_limit", nullable = false)
  private int windowLimit;

  @Column(name = "away_until")
  private LocalDateTime awayUntil;

  @Enumerated(EnumType.STRING)
  @Column(name = "away_reason", length = 20)
  private DmBotAwayReason awayReason;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static DmBotState create(Long conversationId, Long botAvatarId) {
    DmBotState s = new DmBotState();
    s.conversationId = conversationId;
    s.botAvatarId = botAvatarId;
    s.updatedAt = LocalDateTime.now();
    return s;
  }

  // 답장 예약: 아직 대기 중인 답장이 없을 때만 정한다 (이미 있으면 그대로 둔다)
  public boolean scheduleReply(LocalDateTime dueAt) {
    if (replyDueAt != null) {
      return false;
    }
    replyDueAt = dueAt;
    touch();
    return true;
  }

  // 쿨다운 등으로 답장 시각을 다시 정한다
  public void rescheduleReply(LocalDateTime dueAt) {
    replyDueAt = dueAt;
    touch();
  }

  public void clearReply() {
    replyDueAt = null;
    touch();
  }

  public boolean isReplyDue(LocalDateTime now) {
    return replyDueAt != null && !replyDueAt.isAfter(now);
  }

  // 새 10분 구간을 시작한다 (limit은 이번 구간의 답장 한도)
  public void startWindow(LocalDateTime now, int limit) {
    windowStartedAt = now;
    windowReplyCount = 0;
    windowLimit = limit;
    touch();
  }

  public boolean isWindowOpen(LocalDateTime now, int windowMinutes) {
    return windowStartedAt != null
        && now.isBefore(windowStartedAt.plusMinutes(windowMinutes));
  }

  public LocalDateTime windowEndsAt(int windowMinutes) {
    return windowStartedAt == null ? null : windowStartedAt.plusMinutes(windowMinutes);
  }

  public void recordReply() {
    windowReplyCount++;
    replyAttempts = 0;   // 답장했으니 연속 실패 횟수를 되돌린다
    touch();
  }

  // 답장 생성 실패를 기록하고, 연속 실패 횟수를 돌려준다
  public int recordFailure() {
    replyAttempts++;
    touch();
    return replyAttempts;
  }

  // 지금 보낼 답장이 이번 구간의 마지막(N번째)이라 자리 비움 메시지여야 하는지
  public boolean isNextReplyTheLast() {
    return windowLimit > 0 && windowReplyCount + 1 >= windowLimit;
  }

  // 구간의 답장 한도를 다 썼는지 (구간이 끝날 때까지 쿨다운)
  public boolean isWindowFull() {
    return windowLimit > 0 && windowReplyCount >= windowLimit;
  }

  private void touch() {
    updatedAt = LocalDateTime.now();
  }

  // 봇이 자리를 비운 상태로 만든다 (until까지 사용자 입력을 잠근다)
  public void startAway(LocalDateTime until, DmBotAwayReason reason) {
    awayUntil = until;
    awayReason = reason;
    touch();
  }

  public void clearAway() {
    awayUntil = null;
    awayReason = null;
    touch();
  }

  public boolean isAway(LocalDateTime now) {
    return awayUntil != null && awayUntil.isAfter(now);
  }

  // 자리 비움이 끝날 때까지 남은 초 (올림). 자리를 비운 상태가 아니면 0
  public long awayRemainingSeconds(LocalDateTime now) {
    if (!isAway(now)) {
      return 0L;
    }
    long millis = Duration.between(now, awayUntil).toMillis();
    return (millis + 999) / 1000;
  }

}