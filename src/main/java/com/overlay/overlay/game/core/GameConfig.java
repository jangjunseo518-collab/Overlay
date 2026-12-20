package com.overlay.overlay.game.core;

import com.overlay.overlay.game.core.time.DailyResetPolicy;
import com.overlay.overlay.game.core.time.GameClock;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnGameEnabled
public class GameConfig {

  @Bean
  public GameClock gameClock(
      @Value("${game.clock.epoch}") String epoch,
      @Value("${game.clock.game-day-real-minutes}") int gameDayRealMinutes) {
    return new GameClock(Clock.systemUTC(), OffsetDateTime.parse(epoch).toInstant(),
        gameDayRealMinutes);
  }

  @Bean
  public DailyResetPolicy dailyResetPolicy(@Value("${game.reset-hour-kst}") int resetHour) {
    return new DailyResetPolicy(resetHour);
  }
}