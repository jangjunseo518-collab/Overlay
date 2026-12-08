package com.overlay.overlay.dm.bot;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DmBotMinuteLimiterTest {

  @Test
  void 한도까지만_허용하고_1분이_지나면_다시_허용한다() {
    DmBotMinuteLimiter limiter = new DmBotMinuteLimiter(2);

    assertThat(limiter.tryAcquire("daon", 0)).isTrue();
    assertThat(limiter.tryAcquire("daon", 1_000)).isTrue();
    assertThat(limiter.tryAcquire("daon", 2_000)).isFalse();
    assertThat(limiter.tryAcquire("daon", 59_999)).isFalse();
    assertThat(limiter.tryAcquire("daon", 60_000)).isTrue();   // 첫 호출이 1분 지났다
  }

  @Test
  void 거절된_호출은_한도에_포함되지_않는다() {
    DmBotMinuteLimiter limiter = new DmBotMinuteLimiter(1);

    assertThat(limiter.tryAcquire("daon", 0)).isTrue();
    assertThat(limiter.tryAcquire("daon", 10_000)).isFalse();
    assertThat(limiter.tryAcquire("daon", 60_000)).isTrue();
  }

  @Test
  void 키_그룹마다_따로_센다() {
    DmBotMinuteLimiter limiter = new DmBotMinuteLimiter(1);

    assertThat(limiter.tryAcquire("daon", 0)).isTrue();
    assertThat(limiter.tryAcquire("melo", 0)).isTrue();
    assertThat(limiter.tryAcquire("daon", 1)).isFalse();
  }
}