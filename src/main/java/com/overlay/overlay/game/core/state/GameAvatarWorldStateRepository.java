package com.overlay.overlay.game.core.state;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GameAvatarWorldStateRepository
    extends JpaRepository<GameAvatarWorldState, Long> {

  Optional<GameAvatarWorldState> findByAvatarIdAndZoneId(Long avatarId, Long zoneId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from GameAvatarWorldState s "
      + "where s.avatarId = :avatarId and s.zoneId = :zoneId")
  Optional<GameAvatarWorldState> findForUpdate(@Param("avatarId") Long avatarId,
      @Param("zoneId") Long zoneId);
}