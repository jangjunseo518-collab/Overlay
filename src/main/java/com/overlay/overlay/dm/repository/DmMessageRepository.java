package com.overlay.overlay.dm.repository;

import com.overlay.overlay.dm.entity.DmMessage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DmMessageRepository extends JpaRepository<DmMessage, Long> {

  // 방별 가장 최근 메시지
  @Query("""
      SELECT m FROM DmMessage m
      WHERE m.id IN (
          SELECT MAX(m2.id) FROM DmMessage m2
          WHERE m2.conversationId IN :conversationIds
          GROUP BY m2.conversationId
      )
      """)
  List<DmMessage> findLatestByConversationIds(@Param("conversationIds") List<Long> conversationIds);

  // 방별 안읽음 개수: [conversationId, count] 행들
  @Query("""
      SELECT m.conversationId, COUNT(m)
      FROM DmMessage m, DmConversation c
      WHERE m.conversationId = c.id
        AND c.id IN :conversationIds
        AND m.id > (CASE WHEN c.avatarLowId = :avatarId
                         THEN c.lowLastReadId ELSE c.highLastReadId END)
        AND (m.senderAvatarId IS NULL OR m.senderAvatarId <> :avatarId)
      GROUP BY m.conversationId
      """)
  List<Object[]> countUnreadByConversation(
      @Param("conversationIds") List<Long> conversationIds,
      @Param("avatarId") Long avatarId);

  // 처음 열 때: 가장 최근 메시지부터 (내림차순)
  List<DmMessage> findByConversationIdAndIdGreaterThanOrderByIdDesc(
      Long conversationId, Long visibleFromId, Pageable pageable);

  // 위로 스크롤: beforeId 이전 메시지 (내림차순)
  List<DmMessage> findByConversationIdAndIdGreaterThanAndIdLessThanOrderByIdDesc(
      Long conversationId, Long visibleFromId, Long beforeId, Pageable pageable);

  // 폴링: afterId 이후 새 메시지 (오름차순)
  List<DmMessage> findByConversationIdAndIdGreaterThanOrderByIdAsc(
      Long conversationId, Long afterId, Pageable pageable);

  Optional<DmMessage> findTopByConversationIdOrderByIdDesc(Long conversationId);

  // 내가 볼 수 있는 모든 방의 안읽음 메시지 수 (배지용)
  @Query("""
      SELECT COUNT(m)
      FROM DmMessage m, DmConversation c
      WHERE m.conversationId = c.id
        AND (
             (c.avatarLowId = :avatarId AND c.lowLeft = false AND m.id > c.lowLastReadId)
          OR (c.avatarHighId = :avatarId AND c.highLeft = false AND m.id > c.highLastReadId)
        )
        AND (m.senderAvatarId IS NULL OR m.senderAvatarId <> :avatarId)
      """)
  long countUnreadTotal(@Param("avatarId") Long avatarId);

  // 방에서 특정 캐릭터가 마지막으로 보낸 메시지
  Optional<DmMessage> findTopByConversationIdAndSenderAvatarIdOrderByIdDesc(
      Long conversationId, Long senderAvatarId);

  // 특정 메시지 이후에 특정 캐릭터가 보낸 메시지 수
  long countByConversationIdAndSenderAvatarIdAndIdGreaterThan(
      Long conversationId, Long senderAvatarId, Long afterId);

}