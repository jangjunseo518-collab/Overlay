package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameWeatherRule;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameWeatherRuleRepository extends JpaRepository<GameWeatherRule, Long> {

  List<GameWeatherRule> findByProfileId(Long profileId);

  List<GameWeatherRule> findByProfileIdIn(Collection<Long> profileIds);
}