package com.overlay.overlay.game.core.chat;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import java.time.Instant;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NPC 와의 대화 횟수를 센다. 한 아바타가 NPC 한 명과 한 구간(기본 60분)에 정해진 횟수까지 대화할 수 있다.
 *
 * 사용 순서: reserve 로 한 번을 먼저 잡고 -> 대답을 만들고 -> 실패하면 release 로 돌려준다.
 * Gemini 호출은 오래 걸리므로 호출하는 동안 DB 를 잠그지 않도록 reserve/release 는 각각 짧은 트랜잭션이다.
 * 시각(now)을 밖에서 받는 이유는 테스트에서 시간을 정해 두고 확인하기 위해서다.
 */
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class NpcChatLimitService {

  // used: 이번 구간에 쓴 횟수, resetsAt: 횟수가 다시 채워지는 시각
  public record Status(int used, int limit, Instant resetsAt) {

    public int remaining() {
      return Math.max(0, limit - used);
    }
  }

  // granted 가 false 면 횟수가 없어서 잡지 못한 것이다. windowIndex 는 release 에 그대로 넘긴다
  public record Reservation(boolean granted, Status status, long windowIndex) {

  }

  private final GameNpcChatCounterRepository counterRepository;
  private final ChatPolicy policy;

  /** 지금 구간에서 남은 횟수 */
  @Transactional(readOnly = true)
  public Status status(Long avatarId, Long npcId, Instant now) {
    ChatWindow window = ChatWindow.of(now, policy.windowMinutes());
    int used = counterRepository
        .findByAvatarIdAndNpcIdAndWindowIndex(avatarId, npcId, window.index())
        .map(GameNpcChatCounter::getUsed)
        .orElse(0);
    return new Status(used, policy.limit(), window.end());
  }

  /** 횟수를 한 번 잡는다. 남은 횟수가 없으면 granted=false 이고 아무것도 바뀌지 않는다 */
  @Transactional
  public Reservation reserve(Long avatarId, Long npcId, Instant now) {
    ChatWindow window = ChatWindow.of(now, policy.windowMinutes());
    counterRepository.insertIfAbsent(avatarId, npcId, window.index(), LocalDateTime.now());
    GameNpcChatCounter counter = counterRepository
        .findForUpdate(avatarId, npcId, window.index())
        .orElseThrow(() -> new IllegalStateException("대화 횟수 줄을 만들지 못했습니다."));

    if (counter.getUsed() >= policy.limit()) {
      return new Reservation(false,
          new Status(counter.getUsed(), policy.limit(), window.end()), window.index());
    }
    counter.use();
    return new Reservation(true,
        new Status(counter.getUsed(), policy.limit(), window.end()), window.index());
  }

  /** 잡았던 횟수를 돌려준다 (대답을 만들지 못했을 때) */
  @Transactional
  public void release(Long avatarId, Long npcId, long windowIndex) {
    counterRepository.findForUpdate(avatarId, npcId, windowIndex)
        .ifPresent(GameNpcChatCounter::giveBack);
  }
}