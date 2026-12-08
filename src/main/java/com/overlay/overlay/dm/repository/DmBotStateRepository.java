package com.overlay.overlay.dm.repository;

import com.overlay.overlay.dm.entity.DmBotState;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DmBotStateRepository extends JpaRepository<DmBotState, Long> {

  // 답장 시각이 된 방을 오래된 순으로 (B-3에서 잠금 조회로 바꿀 예정)
  List<DmBotState> findByReplyDueAtLessThanEqualOrderByReplyDueAtAsc(
      LocalDateTime now, Pageable pageable);

  // 답장 시각이 지난 예약을 가져간다 (한 번에 한 곳만 성공한다)
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("""
      UPDATE DmBotState s SET s.replyDueAt = NULL
      WHERE s.conversationId = :conversationId
        AND s.replyDueAt IS NOT NULL
        AND s.replyDueAt <= :now
      """)
  int claimDueReply(@Param("conversationId") Long conversationId,
      @Param("now") LocalDateTime now);

  // 방의 봇 상태가 없으면 만든다
  @Modifying(flushAutomatically = true)
  @Query(value = """
      INSERT INTO dm_bot_states
        (conversation_id, bot_avatar_id, window_reply_count, window_limit, updated_at)
      VALUES (:conversationId, :botAvatarId, 0, 0, :now)
      ON CONFLICT (conversation_id) DO NOTHING
      """, nativeQuery = true)
  int insertIfAbsent(@Param("conversationId") Long conversationId,
      @Param("botAvatarId") Long botAvatarId,
      @Param("now") LocalDateTime now);

  // 대기 중인 예약이 없을 때만 예약한다 (이미 있으면 0을 돌려준다)
  @Modifying(flushAutomatically = true)
  @Query("""
      UPDATE DmBotState s SET s.replyDueAt = :dueAt, s.updatedAt = :now
      WHERE s.conversationId = :conversationId AND s.replyDueAt IS NULL
      """)
  int scheduleIfNone(@Param("conversationId") Long conversationId,
      @Param("dueAt") LocalDateTime dueAt,
      @Param("now") LocalDateTime now);

}