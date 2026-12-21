package com.overlay.overlay.game.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.game.core.ap.ApPolicy;
import com.overlay.overlay.game.core.chat.ChatPolicy;
import com.overlay.overlay.game.core.level.LevelCurve;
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
        "game.reset-hour-kst=5",
        "game.ap.daily-grant=20",
        "game.ap.cap=100",
        "game.npc-chat.limit=3",
        "game.npc-chat.window-minutes=60",
        "game.npc-chat.max-message-length=200",
        "game.level.max=100",
        "game.level.exp-base=100",
        "game.level.exp-linear=50",
        "game.level.exp-quad=5"
    ).run(context -> {
      assertThat(context).hasSingleBean(GameClock.class);
      assertThat(context).hasSingleBean(DailyResetPolicy.class);
      assertThat(context).hasSingleBean(ApPolicy.class);
      assertThat(context).hasSingleBean(LevelCurve.class);
      assertThat(context).hasSingleBean(ChatPolicy.class);
    });
  }
}