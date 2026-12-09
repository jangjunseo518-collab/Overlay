package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.BotAffinity;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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

  // 봇이 글에서 언급할 수 있는 사람: 친한 사이, 최근 활동, 한동안 언급 안 함, 공개를 허용한 소개글이 있음
  @Query("""
      select a.avatarId as avatarId, n.note as note
      from BotAffinity a, BotNote n
      where a.botAvatarId = :botAvatarId
        and a.score >= :minScore
        and a.updatedAt >= :activeSince
        and (a.lastMentionedAt is null or a.lastMentionedAt < :mentionableBefore)
        and n.avatarId = a.avatarId
        and n.botAvatarId = a.botAvatarId
        and n.publicAllowed = true
      """)
  List<MentionTarget> findMentionTargets(@Param("botAvatarId") Long botAvatarId,
      @Param("minScore") int minScore,
      @Param("activeSince") LocalDateTime activeSince,
      @Param("mentionableBefore") LocalDateTime mentionableBefore);

  interface MentionTarget {

    Long getAvatarId();

    String getNote();
  }

}