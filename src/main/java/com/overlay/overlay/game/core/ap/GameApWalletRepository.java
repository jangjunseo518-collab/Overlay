package com.overlay.overlay.game.core.ap;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GameApWalletRepository extends JpaRepository<GameApWallet, Long> {

  // 동시에 두 요청이 같은 지갑을 바꾸지 못하도록 잠그고 읽는다
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select w from GameApWallet w where w.avatarId = :avatarId")
  Optional<GameApWallet> findForUpdate(@Param("avatarId") Long avatarId);
}