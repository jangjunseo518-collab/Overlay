package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GamePlace;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GamePlaceRepository extends JpaRepository<GamePlace, Long> {

  List<GamePlace> findByZoneId(Long zoneId);
}