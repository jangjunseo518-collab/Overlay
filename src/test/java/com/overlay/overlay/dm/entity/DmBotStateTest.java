package com.overlay.overlay.dm.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.dm.entity.DmBotState;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DmBotStateTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 15, 0, 0);

  private DmBotState newState() {
    return DmBotState.create(1L, 100L);
  }

  @Test
  void 답장_예약은_이미_대기_중이면_바꾸지_않는다() {
    DmBotState s = newState();

    assertThat(s.scheduleReply(NOW.plusSeconds(30))).isTrue();
    assertThat(s.scheduleReply(NOW.plusSeconds(90))).isFalse();

    assertThat(s.getReplyDueAt()).isEqualTo(NOW.plusSeconds(30));
  }

  @Test
  void 답장_시각이_되면_due가_되고_비우면_아니다() {
    DmBotState s = newState();
    assertThat(s.isReplyDue(NOW)).isFalse();   // 예약 없음

    s.scheduleReply(NOW.plusSeconds(30));
    assertThat(s.isReplyDue(NOW.plusSeconds(29))).isFalse();
    assertThat(s.isReplyDue(NOW.plusSeconds(30))).isTrue();   // 정확히 그 시각도 포함

    s.clearReply();
    assertThat(s.isReplyDue(NOW.plusSeconds(60))).isFalse();
  }

  @Test
  void 구간은_시작_후_정해진_분이_지나면_닫힌다() {
    DmBotState s = newState();
    assertThat(s.isWindowOpen(NOW, 10)).isFalse();   // 시작 전

    s.startWindow(NOW, 12);
    assertThat(s.isWindowOpen(NOW.plusMinutes(9), 10)).isTrue();
    assertThat(s.isWindowOpen(NOW.plusMinutes(10), 10)).isFalse();
    assertThat(s.windowEndsAt(10)).isEqualTo(NOW.plusMinutes(10));
  }

  @Test
  void 마지막_답장은_자리_비움이고_다음에는_구간이_가득_찬다() {
    DmBotState s = newState();
    s.startWindow(NOW, 3);   // 한도 3

    assertThat(s.isNextReplyTheLast()).isFalse();   // 1번째
    s.recordReply();
    assertThat(s.isNextReplyTheLast()).isFalse();   // 2번째
    s.recordReply();
    assertThat(s.isNextReplyTheLast()).isTrue();    // 3번째 = 마지막 = 자리 비움
    assertThat(s.isWindowFull()).isFalse();

    s.recordReply();
    assertThat(s.isWindowFull()).isTrue();          // 쿨다운
  }

  @Test
  void 새_구간을_시작하면_횟수와_한도가_초기화된다() {
    DmBotState s = newState();
    s.startWindow(NOW, 3);
    s.recordReply();
    s.recordReply();
    s.recordReply();
    assertThat(s.isWindowFull()).isTrue();

    s.startWindow(NOW.plusMinutes(10), 15);

    assertThat(s.getWindowReplyCount()).isZero();
    assertThat(s.getWindowLimit()).isEqualTo(15);
    assertThat(s.isWindowFull()).isFalse();
  }

  @Test
  void 구간을_시작하기_전에는_한도가_없어_가득_차지_않는다() {
    DmBotState s = newState();

    assertThat(s.isWindowFull()).isFalse();
    assertThat(s.isNextReplyTheLast()).isFalse();
  }

  @Test
  void 실패는_연속_횟수로_세고_답장하면_초기화된다() {
    DmBotState s = DmBotState.create(1L, 1000L);

    assertThat(s.recordFailure()).isEqualTo(1);
    assertThat(s.recordFailure()).isEqualTo(2);

    s.recordReply();

    assertThat(s.getReplyAttempts()).isZero();
  }

  @Test
  void 자리_비움은_끝나는_시각까지만_유효하다() {
    DmBotState s = newState();
    assertThat(s.isAway(NOW)).isFalse();

    s.startAway(NOW.plusMinutes(5), DmBotAwayReason.COOLDOWN);

    assertThat(s.isAway(NOW)).isTrue();
    assertThat(s.isAway(NOW.plusMinutes(5))).isFalse();   // 끝나는 순간부터 풀린다
    assertThat(s.getAwayReason()).isEqualTo(DmBotAwayReason.COOLDOWN);
  }

  @Test
  void 남은_초는_올림하고_자리_비움이_아니면_0이다() {
    DmBotState s = newState();
    assertThat(s.awayRemainingSeconds(NOW)).isZero();

    s.startAway(NOW.plusSeconds(90).plusNanos(1_000_000), DmBotAwayReason.ERROR);

    assertThat(s.awayRemainingSeconds(NOW)).isEqualTo(91);
    assertThat(s.awayRemainingSeconds(NOW.plusMinutes(10))).isZero();
  }

  @Test
  void 자리_비움을_지우면_시각과_이유가_모두_비워진다() {
    DmBotState s = newState();
    s.startAway(NOW.plusHours(1), DmBotAwayReason.LIMIT);

    s.clearAway();

    assertThat(s.getAwayUntil()).isNull();
    assertThat(s.getAwayReason()).isNull();
    assertThat(s.isAway(NOW)).isFalse();
  }

}