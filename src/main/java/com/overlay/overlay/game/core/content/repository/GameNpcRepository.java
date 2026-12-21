package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameNpc;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameNpcRepository extends JpaRepository<GameNpc, Long> {

  List<GameNpc> findByZoneId(Long zoneId);
}