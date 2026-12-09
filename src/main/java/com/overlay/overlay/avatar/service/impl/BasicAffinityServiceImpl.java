package com.overlay.overlay.avatar.service.impl;

import com.overlay.overlay.avatar.dto.response.AffinityStatusResponse;
import com.overlay.overlay.avatar.entity.AffinityAction;
import com.overlay.overlay.avatar.entity.AffinityLevel;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.BotAffinity;
import com.overlay.overlay.avatar.entity.BotAffinityLog;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotAffinityLogRepository;
import com.overlay.overlay.avatar.repository.BotAffinityRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicAffinityServiceImpl implements AffinityService {

  // 하루의 기준은 한국 시간 자정
  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  // 캐릭터당 한 번만 받는 행동은 대상 번호를 항상 이 값으로 둬서 로그 유일 제약으로 막는다
  private static final long ONCE_KEY = 0L;

  private final BotAffinityRepository affinityRepository;
  private final BotAffinityLogRepository logRepository;
  private final BotPersonaProvider botPersonaProvider;
  private final AvatarRepository avatarRepository;

  @Override
  @Transactional
  public void recordDm(Long avatarId, Long botAvatarId) {
    // DM은 "그날의 첫 DM"만 인정하므로 대상 값으로 오늘 날짜 번호를 쓴다
    record(avatarId, botAvatarId, AffinityAction.DM, LocalDate.now(ZONE).toEpochDay());
  }

  @Override
  @Transactional
  public void recordLike(Long avatarId, Long botAvatarId, Long postId) {
    record(avatarId, botAvatarId, AffinityAction.LIKE, postId);
  }

  @Override
  @Transactional
  public void recordComment(Long avatarId, Long botAvatarId, Long postId) {
    record(avatarId, botAvatarId, AffinityAction.COMMENT, postId);
  }

  @Override
  @Transactional
  public void recordReply(Long avatarId, Long botAvatarId, Long postId) {
    record(avatarId, botAvatarId, AffinityAction.REPLY, postId);
  }

  @Override
  @Transactional
  public void recordNote(Long avatarId, Long botAvatarId) {
    record(avatarId, botAvatarId, AffinityAction.NOTE, ONCE_KEY);
  }

  @Override
  @Transactional
  public void recordFollow(Long avatarId, Long botAvatarId) {
    record(avatarId, botAvatarId, AffinityAction.FOLLOW, ONCE_KEY);
  }


  @Override
  @Transactional(readOnly = true)
  public int getScore(Long avatarId, Long botAvatarId) {
    return affinityRepository.findByAvatarIdAndBotAvatarId(avatarId, botAvatarId)
        .map(BotAffinity::getScore)
        .orElse(0);
  }

  @Override
  @Transactional(readOnly = true)
  public AffinityLevel getLevel(Long avatarId, Long botAvatarId) {
    return AffinityLevel.of(getScore(avatarId, botAvatarId));
  }

  @Override
  @Transactional(readOnly = true)
  public AffinityStatusResponse getStatus(Long userId, Long avatarId, Long botAvatarId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));
    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }
    if (!botPersonaProvider.isBot(botAvatarId)) {
      throw new CustomException(ErrorCode.AFFINITY_INVALID_TARGET);
    }

    int score = getScore(avatarId, botAvatarId);
    return new AffinityStatusResponse(AffinityLevel.of(score), AffinityLevel.progress(score));
  }

  private void record(Long avatarId, Long botAvatarId, AffinityAction action, long targetKey) {
    // 사람이 봇에게 한 행동만 센다
    if (avatarId == null || botAvatarId == null || avatarId.equals(botAvatarId)) {
      return;
    }
    if (!botPersonaProvider.isBot(botAvatarId) || botPersonaProvider.isBot(avatarId)) {
      return;
    }

    LocalDate today = LocalDate.now(ZONE);
    LocalDateTime now = LocalDateTime.now(ZONE);

    affinityRepository.insertIfAbsent(avatarId, botAvatarId, today, now);
    BotAffinity affinity = affinityRepository.findForUpdate(avatarId, botAvatarId)
        .orElseThrow();

    // 같은 쌍은 여기서부터 한 번에 하나씩 처리된다
    if (logRepository.existsByAvatarIdAndBotAvatarIdAndActionAndTargetKey(
        avatarId, botAvatarId, action, targetKey)) {
      return;
    }

    // 하루 상한이 모자라면 남은 만큼만 준다. 한 점도 못 받으면 기록하지 않아서 다른 날 다시 받을 수 있다
    // 소개글/팔로우 보너스는 하루 상한과 상관없이 전부 준다
    int granted = action.countsTowardDailyCap()
        ? Math.min(action.points(), affinity.remainingToday(today))
        : action.points();
    if (granted <= 0) {
      return;
    }

    if (action.countsTowardDailyCap()) {
      affinity.add(granted, today, now);
    } else {
      affinity.addBonus(granted, now);
    }

    logRepository.save(
        BotAffinityLog.create(avatarId, botAvatarId, action, targetKey, granted, now));
    log.info("[호감도] +{}: avatarId={}, botAvatarId={}, action={}, 총점={}",
        granted, avatarId, botAvatarId, action, affinity.getScore());
  }
}