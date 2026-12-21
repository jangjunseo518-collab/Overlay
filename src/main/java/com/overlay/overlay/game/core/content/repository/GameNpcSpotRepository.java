package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameNpcSpot;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameNpcSpotRepository extends JpaRepository<GameNpcSpot, Long> {

  List<GameNpcSpot> findByNpcIdIn(Collection<Long> npcIds);
}