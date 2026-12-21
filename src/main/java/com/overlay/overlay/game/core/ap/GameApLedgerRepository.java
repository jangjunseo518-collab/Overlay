package com.overlay.overlay.game.core.ap;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameApLedgerRepository extends JpaRepository<GameApLedger, Long> {

  List<GameApLedger> findByAvatarIdOrderByIdAsc(Long avatarId);
}