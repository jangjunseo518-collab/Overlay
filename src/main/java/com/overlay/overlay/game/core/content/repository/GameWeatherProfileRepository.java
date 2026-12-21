package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameWeatherProfile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameWeatherProfileRepository extends JpaRepository<GameWeatherProfile, Long> {

  List<GameWeatherProfile> findByZoneId(Long zoneId);
}