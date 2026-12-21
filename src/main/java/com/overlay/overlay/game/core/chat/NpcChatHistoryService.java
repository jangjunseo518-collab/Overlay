package com.overlay.overlay.game.core.chat;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 아바타와 NPC 의 대화 기록을 저장하고 최근 대화를 불러온다
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class NpcChatHistoryService {

  private static final int MAX_STORED_LENGTH = 1000;

  private final GameNpcChatMessageRepository messageRepository;

  @Transactional
  public void add(Long avatarId, Long npcId, ChatRole role, String text) {
    String stored = text.length() > MAX_STORED_LENGTH ? text.substring(0, MAX_STORED_LENGTH) : text;
    messageRepository.save(GameNpcChatMessage.create(avatarId, npcId, role, stored));
  }

  /** 가장 최근 대화 limit 개를 오래된 순으로 돌려준다 */
  @Transactional(readOnly = true)
  public List<GameNpcChatMessage> recent(Long avatarId, Long npcId, int limit) {
    List<GameNpcChatMessage> latestFirst = new ArrayList<>(messageRepository
        .findByAvatarIdAndNpcIdOrderByIdDesc(avatarId, npcId, PageRequest.of(0, limit)));
    Collections.reverse(latestFirst);
    return latestFirst;
  }
}