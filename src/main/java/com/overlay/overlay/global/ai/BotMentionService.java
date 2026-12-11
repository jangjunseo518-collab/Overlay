package com.overlay.overlay.global.ai;

import com.overlay.overlay.avatar.entity.AffinityLevel;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotAffinityRepository;
import com.overlay.overlay.avatar.repository.BotAffinityRepository.MentionTarget;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 봇이 자기 글에서 언급할 사람을 고른다
@Service
@RequiredArgsConstructor
public class BotMentionService {

  static final double MENTION_RATE = 0.2;   // 글 하나에서 누군가를 언급할 확률
  static final int ACTIVE_DAYS = 14;        // 이 기간 안에 활동한 사람만
  static final int COOLDOWN_DAYS = 3;       // 같은 사람은 이 기간 동안 다시 언급하지 않는다
  static final double PROFILE_RATE = 0.3;   // 언급할 때 소개글 대신 공개 프로필을 참고하게 하는 확률

  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

  private final BotAffinityRepository affinityRepository;
  private final AvatarRepository avatarRepository;
  private final Random random = new Random();

  public record Target(
      Long avatarId,
      String name,
      String note,
      String profileContext) {
  }

  // 일부 확률로, 언급할 사람을 한 명 고른다 (없으면 비어 있다)
  public Optional<Target> pickTarget(Long botAvatarId) {
    if (random.nextDouble() >= MENTION_RATE) {
      return Optional.empty();
    }
    return findTarget(botAvatarId);
  }

  Optional<Target> findTarget(Long botAvatarId) {
    LocalDateTime now = LocalDateTime.now(ZONE);
    List<MentionTarget> candidates = affinityRepository.findMentionTargets(
        botAvatarId, AffinityLevel.CLOSE_SCORE,
        now.minusDays(ACTIVE_DAYS), now.minusDays(COOLDOWN_DAYS));
    if (candidates.isEmpty()) {
      return Optional.empty();
    }

    MentionTarget picked = candidates.get(random.nextInt(candidates.size()));
    return avatarRepository.findById(picked.getAvatarId())
        .map(a -> new Target(a.getId(), a.getName(), picked.getNote(), pickProfile(a)));
  }

  // 소개글에 더해서가 아니라 소개글 대신 쓴다. 참고 정보는 한 번에 한 종류만 준다
  private String pickProfile(Avatar avatar) {
    if (random.nextDouble() >= PROFILE_RATE) {
      return null;
    }
    return BotCommentService.profileContext(avatar, random.nextBoolean());
  }

  @Transactional
  public void markMentioned(Long avatarId, Long botAvatarId) {
    affinityRepository.findByAvatarIdAndBotAvatarId(avatarId, botAvatarId)
        .ifPresent(a -> a.markMentioned(LocalDateTime.now(ZONE)));
  }
}