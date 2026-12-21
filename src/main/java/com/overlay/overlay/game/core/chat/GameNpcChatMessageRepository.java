package com.overlay.overlay.game.core.chat;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameNpcChatMessageRepository extends JpaRepository<GameNpcChatMessage, Long> {

  // 최신 순으로 돌려준다 (서비스에서 오래된 순으로 뒤집는다)
  List<GameNpcChatMessage> findByAvatarIdAndNpcIdOrderByIdDesc(
      Long avatarId, Long npcId, Pageable pageable);
}