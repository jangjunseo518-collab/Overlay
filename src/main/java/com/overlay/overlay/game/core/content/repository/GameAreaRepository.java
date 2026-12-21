package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameArea;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameAreaRepository extends JpaRepository<GameArea, Long> {

  List<GameArea> findByZoneId(Long zoneId);
}