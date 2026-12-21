package com.overlay.overlay.game.core.state;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.level.LevelCurve;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 아바타의 세계관별 레벨, 경험치, 현재 위치를 다룬다. 처음 조회하면 레벨 1 로 만들어진다
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional
public class AvatarWorldStateService {

  private final GameAvatarWorldStateRepository stateRepository;
  private final GamePlaceRepository placeRepository;
  private final LevelCurve levelCurve;

  public GameAvatarWorldState getOrCreate(Long avatarId, Long zoneId) {
    return stateRepository.findByAvatarIdAndZoneId(avatarId, zoneId)
        .orElseGet(() -> stateRepository.save(GameAvatarWorldState.create(avatarId, zoneId)));
  }

  /** 경험치를 얻고 레벨을 다시 계산한다. 최대 레벨에서는 더 쌓이지 않는다 */
  public GameAvatarWorldState gainExp(Long avatarId, Long zoneId, long amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException("경험치는 1 이상이어야 합니다: " + amount);
    }
    GameAvatarWorldState state = lock(avatarId, zoneId);
    long room = Math.max(0L, levelCurve.maxTotalExp() - state.getExp());
    long total = state.getExp() + Math.min(amount, room);
    state.applyProgress(levelCurve.levelFor(total), total);
    return state;
  }

  /** 현재 위치를 옮긴다. 이 세계관에 속한 장소여야 한다 */
  public GameAvatarWorldState moveTo(Long avatarId, Long zoneId, Long placeId) {
    GamePlace place = placeRepository.findById(placeId)
        .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 장소: " + placeId));
    if (!place.getZoneId().equals(zoneId)) {
      throw new IllegalArgumentException("다른 세계관의 장소입니다: " + place.getCode());
    }
    GameAvatarWorldState state = lock(avatarId, zoneId);
    state.moveTo(placeId);
    return state;
  }

  private GameAvatarWorldState lock(Long avatarId, Long zoneId) {
    return stateRepository.findForUpdate(avatarId, zoneId)
        .orElseGet(() -> stateRepository.save(GameAvatarWorldState.create(avatarId, zoneId)));
  }
}