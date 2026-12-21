package com.overlay.overlay.game.core.content.entity;

import com.overlay.overlay.game.core.weather.Season;
import com.overlay.overlay.game.core.weather.WeatherType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 한 프로필에서 (보이는) 계절별로 어떤 날씨가 얼마의 가중치로 나오는지
@Entity
@Table(name = "game_weather_rules")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameWeatherRule {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "profile_id", nullable = false)
  private Long profileId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Season season;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private WeatherType weather;

  @Column(nullable = false)
  private int weight;

  public static GameWeatherRule create(Long profileId, Season season, WeatherType weather,
      int weight) {
    GameWeatherRule r = new GameWeatherRule();
    r.profileId = profileId;
    r.season = season;
    r.weather = weather;
    r.weight = weight;
    return r;
  }
}