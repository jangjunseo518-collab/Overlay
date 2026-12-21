package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameCodexCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameCodexCategoryRepository extends JpaRepository<GameCodexCategory, Long> {

  List<GameCodexCategory> findByZoneId(Long zoneId);
}