package com.overlay.overlay.game.core.weather;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.entity.GameWeatherProfile;
import com.overlay.overlay.game.core.content.entity.GameWeatherRule;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameWeatherProfileRepository;
import com.overlay.overlay.game.core.content.repository.GameWeatherRuleRepository;
import com.overlay.overlay.game.core.time.GameTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 장소의 계절과 날씨를 알려준다 (저장하지 않고 계산). 프로필이 없는 장소(실내)는 날씨가 없다
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WeatherService {

  private final GamePlaceRepository placeRepository;
  private final GameWeatherProfileRepository profileRepository;
  private final GameWeatherRuleRepository ruleRepository;

  public Optional<Weather> weatherAt(Long placeId, GameTime time) {
    GamePlace place = placeRepository.findById(placeId)
        .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 장소: " + placeId));
    if (place.getWeatherProfileId() == null) {
      return Optional.empty();
    }
    GameWeatherProfile profile = profileRepository.findById(place.getWeatherProfileId())
        .orElseThrow(() -> new IllegalStateException(
            "장소 " + place.getCode() + " 의 날씨 프로필이 없음"));
    if (!profile.isActive()) {
      return Optional.empty();
    }

    Map<Season, List<WeatherRules.Outcome>> outcomes = new EnumMap<>(Season.class);
    for (GameWeatherRule rule : ruleRepository.findByProfileId(profile.getId())) {
      outcomes.computeIfAbsent(rule.getSeason(), k -> new ArrayList<>())
          .add(new WeatherRules.Outcome(rule.getWeather(), rule.getWeight()));
    }
    WeatherRules rules = new WeatherRules(
        SeasonRemapCodec.parse(profile.getSeasonRemap()), outcomes);
    return Optional.of(WeatherCalculator.at(profile.getCode(), rules, time));
  }
}