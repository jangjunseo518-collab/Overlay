package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameZone;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameZoneRepository extends JpaRepository<GameZone, Long> {

  Optional<GameZone> findByCode(String code);

  // SNS 세계관 하나에 연결된 게임 세계관
  Optional<GameZone> findFirstByWorldIdAndActiveTrue(Long worldId);
}