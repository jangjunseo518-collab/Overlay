package com.overlay.overlay.world.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.dto.response.WorldLikeResponse;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.entity.WorldLike;
import com.overlay.overlay.world.repository.WorldLikeRepository;
import com.overlay.overlay.world.repository.WorldRepository;
import com.overlay.overlay.world.service.WorldLikeService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicWorldLikeServiceImpl implements WorldLikeService {

  private final WorldLikeRepository worldLikeRepository;
  private final WorldRepository worldRepository;
  private final UserRepository userRepository;

  @Override
  @Transactional
  public WorldLikeResponse toggleLike(Long userId, Long worldId) {
    log.info("[WorldLike] 토글 요청: userId={}, worldId={}", userId, worldId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    Optional<WorldLike> existingLike = worldLikeRepository.findByWorldAndAvatar(world, avatar);

    boolean liked;
    if (existingLike.isPresent()) {
      worldLikeRepository.delete(existingLike.get());
      liked = false;
    } else {
      WorldLike worldLike = WorldLike.builder()
          .world(world)
          .avatar(avatar)
          .build();
      worldLikeRepository.save(worldLike);
      liked = true;
    }

    long likeCount = worldLikeRepository.countByWorld(world);

    log.info("[WorldLike] 토글 완료: worldId={}, liked={}, likeCount={}", worldId, liked, likeCount);

    return WorldLikeResponse.of(liked, likeCount);
  }
}