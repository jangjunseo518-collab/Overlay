package com.overlay.overlay.game.core;

import com.overlay.overlay.game.core.ap.ApPolicy;
import com.overlay.overlay.game.core.chat.ChatPolicy;
import com.overlay.overlay.game.core.level.LevelCurve;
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

  @Bean
  public ApPolicy apPolicy(
      @Value("${game.ap.daily-grant}") int dailyGrant,
      @Value("${game.ap.cap}") int cap) {
    return new ApPolicy(dailyGrant, cap);
  }
  @Bean
  public ChatPolicy chatPolicy(
      @Value("${game.npc-chat.limit}") int limit,
      @Value("${game.npc-chat.window-minutes}") int windowMinutes,
      @Value("${game.npc-chat.max-message-length}") int maxMessageLength) {
    return new ChatPolicy(limit, windowMinutes, maxMessageLength);
  }

  @Bean
  public LevelCurve levelCurve(
      @Value("${game.level.max}") int max,
      @Value("${game.level.exp-base}") long base,
      @Value("${game.level.exp-linear}") long linear,
      @Value("${game.level.exp-quad}") long quad) {
    return new LevelCurve(max, base, linear, quad);
  }
}