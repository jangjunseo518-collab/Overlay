package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.BotAffinity;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BotAffinityRepository extends JpaRepository<BotAffinity, Long> {

  Optional<BotAffinity> findByAvatarIdAndBotAvatarId(Long avatarId, Long botAvatarId);

  // 같은 쌍의 점수 기록이 동시에 들어와도 하루 상한이 넘지 않도록 행을 잠근다
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from BotAffinity a "
      + "where a.avatarId = :avatarId and a.botAvatarId = :botAvatarId")
  Optional<BotAffinity> findForUpdate(@Param("avatarId") Long avatarId,
      @Param("botAvatarId") Long botAvatarId);

  // 처음 만나는 쌍이면 0점으로 만든다. 동시에 만들어도 오류 없이 하나만 생긴다
  @Modifying
  @Query(value = """
      INSERT INTO bot_affinities
          (avatar_id, bot_avatar_id, score, today_gained, gained_date, updated_at)
      VALUES (:avatarId, :botAvatarId, 0, 0, :today, :now)
      ON CONFLICT (avatar_id, bot_avatar_id) DO NOTHING
      """, nativeQuery = true)
  int insertIfAbsent(@Param("avatarId") Long avatarId, @Param("botAvatarId") Long botAvatarId,
      @Param("today") LocalDate today, @Param("now") LocalDateTime now);
}