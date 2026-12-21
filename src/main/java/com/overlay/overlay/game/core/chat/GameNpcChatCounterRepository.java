package com.overlay.overlay.game.core.chat;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GameNpcChatCounterRepository extends JpaRepository<GameNpcChatCounter, Long> {

  Optional<GameNpcChatCounter> findByAvatarIdAndNpcIdAndWindowIndex(
      Long avatarId, Long npcId, long windowIndex);

  // 동시에 두 요청이 같은 줄을 바꾸지 못하도록 잠그고 읽는다
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from GameNpcChatCounter c "
      + "where c.avatarId = :avatarId and c.npcId = :npcId and c.windowIndex = :windowIndex")
  Optional<GameNpcChatCounter> findForUpdate(@Param("avatarId") Long avatarId,
      @Param("npcId") Long npcId, @Param("windowIndex") long windowIndex);

  // 줄이 없을 때만 만든다. 첫 대화를 동시에 두 번 눌러도 오류 없이 한 줄만 생긴다
  @Modifying
  @Query(value = "INSERT INTO game_npc_chat_counters "
      + "(avatar_id, npc_id, window_index, used, updated_at) "
      + "VALUES (:avatarId, :npcId, :windowIndex, 0, :now) "
      + "ON CONFLICT (avatar_id, npc_id, window_index) DO NOTHING", nativeQuery = true)
  int insertIfAbsent(@Param("avatarId") Long avatarId, @Param("npcId") Long npcId,
      @Param("windowIndex") long windowIndex, @Param("now") LocalDateTime now);
}