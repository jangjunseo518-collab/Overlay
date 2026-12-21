package com.overlay.overlay.game.core.scene;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.ap.ApReason;
import com.overlay.overlay.game.core.ap.ApWalletService;
import com.overlay.overlay.game.core.ap.InsufficientApException;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.entity.GameZone;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.game.core.level.LevelCurve;
import com.overlay.overlay.game.core.move.MovementService;
import com.overlay.overlay.game.core.npc.NpcLineService;
import com.overlay.overlay.game.core.npc.NpcLocationService;
import com.overlay.overlay.game.core.state.AvatarWorldStateService;
import com.overlay.overlay.game.core.state.GameAvatarWorldState;
import com.overlay.overlay.game.core.time.GameClock;
import com.overlay.overlay.game.core.time.GameTime;
import com.overlay.overlay.game.core.weather.Weather;
import com.overlay.overlay.game.core.weather.WeatherService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 한 아바타가 한 세계관에서 보는 장면과 이동. 이동은 한 트랜잭션이라 AP 를 깎고 위치를 옮기는
 * 중간에 실패하면 전부 되돌아간다. 처음 들어오면 세계관의 시작 장소에 선다.
 * 시각(now)을 밖에서 받는 이유는 테스트에서 시간을 정해 두고 확인하기 위해서다.
 */
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
@Transactional
public class SceneService {

  private final AvatarRepository avatarRepository;
  private final GameZoneRepository zoneRepository;
  private final GamePlaceRepository placeRepository;
  private final AvatarWorldStateService stateService;
  private final MovementService movementService;
  private final NpcLocationService npcLocationService;
  private final NpcLineService npcLineService;
  private final WeatherService weatherService;
  private final ApWalletService walletService;
  private final GameClock gameClock;
  private final LevelCurve levelCurve;

  public SceneResponse scene(Long userId, Long avatarId, String zoneCode, Instant now) {
    GameZone zone = open(userId, avatarId, zoneCode);
    GameAvatarWorldState state = enter(avatarId, zone);
    return build(zone, state, avatarId, now);
  }

  public SceneResponse move(Long userId, Long avatarId, String zoneCode, String toPlaceCode,
      Instant now) {
    GameZone zone = open(userId, avatarId, zoneCode);
    GameAvatarWorldState state = enter(avatarId, zone);
    GamePlace current = placeRepository.findById(state.getCurrentPlaceId())
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_PLACE_NOT_FOUND));

    MovementService.ExitView exit = movementService.exitsFrom(current, state.getLevel()).stream()
        .filter(e -> e.place().getCode().equals(toPlaceCode))
        .findFirst()
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_MOVE_NOT_ALLOWED));
    if (exit.locked()) {
      throw new CustomException(ErrorCode.GAME_LEVEL_TOO_LOW);
    }
    if (exit.apCost() > 0) {
      try {
        walletService.spend(avatarId, exit.apCost(), ApReason.CONTENT_ENTRY, toPlaceCode, now);
      } catch (InsufficientApException e) {
        throw new CustomException(ErrorCode.GAME_AP_INSUFFICIENT);
      }
    }
    state = stateService.moveTo(avatarId, zone.getId(), exit.place().getId());
    return build(zone, state, avatarId, now);
  }

  // 내 아바타인지, 있는 세계관인지 확인한다
  private GameZone open(Long userId, Long avatarId, String zoneCode) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));
    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }
    return zoneRepository.findByCode(zoneCode)
        .filter(GameZone::isActive)
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_ZONE_NOT_FOUND));
  }

  // 위치가 없거나 사라진 장소면 시작 장소로 보낸다
  private GameAvatarWorldState enter(Long avatarId, GameZone zone) {
    GameAvatarWorldState state = stateService.getOrCreate(avatarId, zone.getId());
    boolean placed = state.getCurrentPlaceId() != null
        && placeRepository.findById(state.getCurrentPlaceId())
        .filter(GamePlace::isActive).isPresent();
    if (placed) {
      return state;
    }
    if (zone.getStartPlaceId() == null) {
      throw new CustomException(ErrorCode.GAME_NO_START_PLACE);
    }
    return stateService.moveTo(avatarId, zone.getId(), zone.getStartPlaceId());
  }

  private SceneResponse build(GameZone zone, GameAvatarWorldState state, Long avatarId,
      Instant now) {
    GamePlace place = placeRepository.findById(state.getCurrentPlaceId())
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_PLACE_NOT_FOUND));
    GameTime time = gameClock.at(now);

    Optional<Weather> weather = weatherService.weatherAt(place.getId(), time);
    List<GameNpc> npcs = npcLocationService.npcsAt(zone.getId(), place.getId(), time);
    Map<Long, String> greetings = npcLineService.greetings(npcs, avatarId, time);
    List<MovementService.ExitView> exits = movementService.exitsFrom(place, state.getLevel());

    int level = state.getLevel();
    SceneResponse.PlayerInfo player = new SceneResponse.PlayerInfo(
        level,
        state.getExp(),
        state.getExp() - levelCurve.totalExpFor(level),
        levelCurve.expToNext(level),
        walletService.balance(avatarId, now));

    return new SceneResponse(
        zone.getCode(),
        zone.getName(),
        new SceneResponse.PlaceInfo(place.getCode(), place.getName(), place.getKind().name(),
            place.getDescription(), place.getImageKey()),
        new SceneResponse.TimeInfo(time.dayIndex(), time.slot().name()),
        weather.map(w -> new SceneResponse.WeatherInfo(w.season().name(), w.type().name()))
            .orElse(null),
        npcs.stream()
            .map(n -> new SceneResponse.NpcInfo(n.getCode(), n.getName(), n.getDescription(),
                n.getImageKey(), greetings.get(n.getId())))
            .toList(),
        exits.stream()
            .map(e -> new SceneResponse.ExitInfo(e.place().getCode(), e.place().getName(),
                e.apCost(), e.place().getMinLevel(), e.locked()))
            .toList(),
        player);
  }
}