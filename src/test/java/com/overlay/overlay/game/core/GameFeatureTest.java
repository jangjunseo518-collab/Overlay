package com.overlay.overlay.game.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.game.core.time.DailyResetPolicy;
import com.overlay.overlay.game.core.time.GameClock;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class GameFeatureTest {

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withUserConfiguration(GameConfig.class);

  @Test
  void 스위치가_없으면_게임_빈이_만들어지지_않는다() {
    runner.run(context -> {
      assertThat(context).doesNotHaveBean(GameClock.class);
      assertThat(context).doesNotHaveBean(DailyResetPolicy.class);
    });
  }

  @Test
  void 스위치가_꺼져_있으면_게임_빈이_만들어지지_않는다() {
    runner.withPropertyValues("game.enabled=false").run(context ->
        assertThat(context).doesNotHaveBean(GameClock.class));
  }

  @Test
  void 스위치를_켜면_게임_빈이_만들어진다() {
    runner.withPropertyValues(
        "game.enabled=true",
        "game.clock.epoch=2027-01-01T05:00:00+09:00",
        "game.clock.game-day-real-minutes=300",
        "game.reset-hour-kst=5"
    ).run(context -> {
      assertThat(context).hasSingleBean(GameClock.class);
      assertThat(context).hasSingleBean(DailyResetPolicy.class);
    });
  }
}