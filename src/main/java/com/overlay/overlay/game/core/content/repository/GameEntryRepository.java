package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameEntryRepository extends JpaRepository<GameEntry, Long> {

  List<GameEntry> findByZoneId(Long zoneId);
}