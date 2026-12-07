package com.overlay.overlay.dm.repository;

import com.overlay.overlay.dm.entity.DmConversation;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DmConversationRepository extends JpaRepository<DmConversation, Long> {

  Optional<DmConversation> findByAvatarLowIdAndAvatarHighId(Long lowId, Long highId);

  // 같은 쌍의 방이 이미 있으면 아무 것도 하지 않는다(동시 생성 안전)
  @Modifying
  @Query(value = """
      INSERT INTO dm_conversations (avatar_low_id, avatar_high_id, created_at)
      VALUES (:lowId, :highId, :now)
      ON CONFLICT (avatar_low_id, avatar_high_id) DO NOTHING
      """, nativeQuery = true)
  int insertIfAbsent(@Param("lowId") Long lowId,
      @Param("highId") Long highId,
      @Param("now") LocalDateTime now);

  // 내가 나가지 않은 방을 최근 메시지 순으로
  @Query("""
      SELECT c FROM DmConversation c
      WHERE (c.avatarLowId = :avatarId AND c.lowLeft = false)
         OR (c.avatarHighId = :avatarId AND c.highLeft = false)
      ORDER BY c.lastMessageAt DESC NULLS LAST
      """)
  List<DmConversation> findVisibleByAvatar(@Param("avatarId") Long avatarId);

  // 양쪽 모두 없는(캐릭터 삭제 또는 나감) 방 삭제. 메시지는 DB의 CASCADE로 함께 삭제된다
  @Modifying
  @Query("""
      DELETE FROM DmConversation c
      WHERE (c.avatarLowId IS NULL OR c.lowLeft = true)
        AND (c.avatarHighId IS NULL OR c.highLeft = true)
      """)
  int deleteDeadConversations();
}