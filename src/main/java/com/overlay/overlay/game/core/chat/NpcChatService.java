package com.overlay.overlay.game.core.chat;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.dm.bot.DmBotQuotaService;
import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import com.overlay.overlay.game.core.content.entity.GameNpc;
import com.overlay.overlay.game.core.content.entity.GamePlace;
import com.overlay.overlay.game.core.content.entity.GameZone;
import com.overlay.overlay.game.core.content.repository.GameNpcRepository;
import com.overlay.overlay.game.core.content.repository.GamePlaceRepository;
import com.overlay.overlay.game.core.content.repository.GameZoneRepository;
import com.overlay.overlay.game.core.npc.NpcLineService;
import com.overlay.overlay.game.core.npc.NpcLocationService;
import com.overlay.overlay.game.core.state.AvatarWorldStateService;
import com.overlay.overlay.game.core.state.GameAvatarWorldState;
import com.overlay.overlay.game.core.time.GameClock;
import com.overlay.overlay.game.core.time.GameTime;
import com.overlay.overlay.game.core.weather.Weather;
import com.overlay.overlay.game.core.weather.WeatherService;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.global.ai.BotPersonaTexts;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 아바타가 NPC 와 나누는 대화.
 *
 * Gemini 호출은 오래 걸리므로 호출하는 동안 DB 트랜잭션을 잡고 있지 않는다. 그래서 이 클래스 자체는
 * 트랜잭션이 없고, 준비 단계만 TransactionTemplate 으로 짧게 묶는다. 횟수 잡기/돌려주기, 기록 저장은
 * 각자 짧은 트랜잭션이다.
 *
 * 말 보내기 순서: 메시지 검사 -> NPC 가 이 장소에 있는지 -> 횟수 잡기 -> Gemini 한도 확인 -> 대답 만들기
 * -> 기록 저장. 횟수가 없거나 한도에 걸렸거나 대답을 만들지 못하면 "바쁘다"는 말로 대신하고,
 * 잡았던 횟수는 돌려준다.
 */
@Slf4j
@Service
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class NpcChatService {

  static final int HISTORY_FOR_PROMPT = 6;
  static final int HISTORY_FOR_SCREEN = 20;
  static final int MAX_REPLY_LENGTH = 400;

  // 화면에 보여 줄 횟수 정보
  public record ChatStatus(int remaining, int limit, Instant resetsAt) {

  }

  public record HistoryLine(String role, String text) {

  }

  public record ChatState(String npcCode, String npcName, ChatStatus status,
                          List<HistoryLine> history) {

  }

  // result: REPLY(대답함) 또는 BUSY(바빠서 못 함). BUSY 일 때 farewell 은 NPC 가 자리를 뜰 때 하는 말
  public record ChatReply(String result, String reply, String farewell, ChatStatus status) {

  }

  // 준비 단계에서 모아 둔 값. 트랜잭션 밖에서 쓴다
  private record Target(Long userId, Long avatarId, Long npcId, String npcCode, Long botAvatarId,
                        String farewell, NpcChatPromptBuilder.Context context,
                        String characterDescription,
                        List<NpcChatPromptBuilder.Turn> history) {

  }

  private final AvatarRepository avatarRepository;
  private final GameZoneRepository zoneRepository;
  private final GameNpcRepository npcRepository;
  private final GamePlaceRepository placeRepository;
  private final AvatarWorldStateService stateService;
  private final NpcLocationService npcLocationService;
  private final WeatherService weatherService;
  private final NpcLineService lineService;
  private final NpcChatLimitService limitService;
  private final NpcChatHistoryService historyService;
  private final DmBotQuotaService quotaService;
  private final BotPersonaProvider botPersonaProvider;
  private final GameClock gameClock;
  private final ChatPolicy policy;
  private final TransactionTemplate tx;

  /** 대화창을 열 때: 남은 횟수와 최근 대화 */
  public ChatState state(Long userId, Long avatarId, String zoneCode, String npcCode,
      Instant now) {
    Target target = tx.execute(s -> prepare(userId, avatarId, zoneCode, npcCode, now));
    NpcChatLimitService.Status status = limitService.status(avatarId, target.npcId(), now);
    List<HistoryLine> history = historyService
        .recent(avatarId, target.npcId(), HISTORY_FOR_SCREEN).stream()
        .map(m -> new HistoryLine(m.getRole().name(), m.getText()))
        .toList();
    return new ChatState(npcCode, target.context().npcName(), toStatus(status), history);
  }

  /** 말 보내기 */
  public ChatReply send(Long userId, Long avatarId, String zoneCode, String npcCode,
      String rawMessage, Instant now) {
    String message = validate(rawMessage);
    Target target = tx.execute(s -> prepare(userId, avatarId, zoneCode, npcCode, now));

    // 봇과 연결되지 않은 NPC 는 아직 대답할 수 없다
    if (target.botAvatarId() == null) {
      return busy(target, now);
    }

    NpcChatLimitService.Reservation reservation =
        limitService.reserve(avatarId, target.npcId(), now);
    if (!reservation.granted()) {
      return new ChatReply("BUSY", lineService.busyLine(npcOf(target), avatarId, now),
          target.farewell(), toStatus(reservation.status()));
    }

    DmBotQuotaService.Result quota = quotaService.tryAcquire(target.botAvatarId(), userId);
    if (quota != DmBotQuotaService.Result.OK) {
      log.info("[NPC대화] Gemini 한도로 대답하지 않음: result={}, npc={}", quota, npcCode);
      return giveUp(target, reservation, now);
    }

    String reply;
    try {
      String prompt = NpcChatPromptBuilder.build(target.characterDescription(),
          target.context(), target.history(), message);
      reply = clean(botPersonaProvider.generate(target.botAvatarId(), prompt));
    } catch (Exception e) {
      log.error("[NPC대화] 대답 생성 실패: avatarId={}, npc={}", avatarId, npcCode, e);
      return giveUp(target, reservation, now);
    }

    historyService.add(avatarId, target.npcId(), ChatRole.USER, message);
    historyService.add(avatarId, target.npcId(), ChatRole.NPC, reply);
    return new ChatReply("REPLY", reply, null, toStatus(reservation.status()));
  }

  // 잡았던 횟수를 돌려주고 "바쁘다"로 대신한다
  private ChatReply giveUp(Target target, NpcChatLimitService.Reservation reservation,
      Instant now) {
    limitService.release(target.avatarId(), target.npcId(), reservation.windowIndex());
    return busy(target, now);
  }

  private ChatReply busy(Target target, Instant now) {
    NpcChatLimitService.Status status = limitService.status(target.avatarId(), target.npcId(), now);
    return new ChatReply("BUSY", lineService.busyLine(npcOf(target), target.avatarId(), now),
        target.farewell(), toStatus(status));
  }

  // busyLine 은 NPC 의 id 와 code 만 쓰므로 필요한 값만 담아 둔 가벼운 객체를 만든다
  private GameNpc npcOf(Target target) {
    return npcRepository.findById(target.npcId())
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_NPC_NOT_FOUND));
  }

  // 내 아바타인지, NPC 가 있고 지금 이 장소에 있는지 확인하고, 대답에 필요한 값을 모은다
  private Target prepare(Long userId, Long avatarId, String zoneCode, String npcCode,
      Instant now) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));
    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }
    GameZone zone = zoneRepository.findByCode(zoneCode)
        .filter(GameZone::isActive)
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_ZONE_NOT_FOUND));
    GameNpc npc = npcRepository.findByZoneId(zone.getId()).stream()
        .filter(n -> n.isActive() && n.getCode().equals(npcCode))
        .findFirst()
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_NPC_NOT_FOUND));

    GameAvatarWorldState state = stateService.getOrCreate(avatarId, zone.getId());
    if (state.getCurrentPlaceId() == null) {
      throw new CustomException(ErrorCode.GAME_NPC_NOT_HERE);
    }
    GameTime time = gameClock.at(now);
    boolean here = npcLocationService.npcsAt(zone.getId(), state.getCurrentPlaceId(), time)
        .stream().anyMatch(n -> n.getId().equals(npc.getId()));
    if (!here) {
      throw new CustomException(ErrorCode.GAME_NPC_NOT_HERE);
    }

    GamePlace place = placeRepository.findById(state.getCurrentPlaceId())
        .orElseThrow(() -> new CustomException(ErrorCode.GAME_PLACE_NOT_FOUND));
    String weatherLabel = weatherService.weatherAt(place.getId(), time)
        .map(Weather::type).map(t -> t.getLabel()).orElse(null);

    Long botId = npc.getAvatarId();
    String character = botId == null ? null : BotPersonaTexts.getCharacterDescription(botId);
    NpcChatPromptBuilder.Context context = new NpcChatPromptBuilder.Context(
        npc.getName(), place.getName(), time.slot().getLabel(), weatherLabel,
        avatar.getName(), state.getLevel());
    List<NpcChatPromptBuilder.Turn> history = historyService
        .recent(avatarId, npc.getId(), HISTORY_FOR_PROMPT).stream()
        .map(m -> new NpcChatPromptBuilder.Turn(m.getRole(), m.getText()))
        .toList();

    return new Target(userId, avatarId, npc.getId(), npc.getCode(), botId,
        npc.getFarewellLine(), context, character, history);
  }

  private String validate(String raw) {
    String message = raw == null ? "" : raw.strip();
    if (message.isEmpty() || message.length() > policy.maxMessageLength()) {
      throw new CustomException(ErrorCode.GAME_CHAT_MESSAGE_INVALID);
    }
    return message;
  }

  // 앞뒤 공백과 감싼 따옴표를 없애고 너무 길면 자른다. 비어 있으면 실패로 본다
  private String clean(String generated) {
    String text = generated == null ? "" : generated.strip();
    if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
      text = text.substring(1, text.length() - 1).strip();
    }
    if (text.isEmpty()) {
      throw new IllegalStateException("NPC 대답이 비어 있습니다.");
    }
    return text.length() > MAX_REPLY_LENGTH ? text.substring(0, MAX_REPLY_LENGTH) : text;
  }

  private ChatStatus toStatus(NpcChatLimitService.Status status) {
    return new ChatStatus(status.remaining(), status.limit(), status.resetsAt());
  }
}