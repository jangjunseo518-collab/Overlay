package com.overlay.overlay.world.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.global.file.FileStorageService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.dto.WorldCreateRequest;
import com.overlay.overlay.world.dto.WorldUpdateRequest;
import com.overlay.overlay.world.dto.response.WorldListResponse;
import com.overlay.overlay.world.dto.response.WorldResponse;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldLikeRepository;
import com.overlay.overlay.world.repository.WorldRepository;
import com.overlay.overlay.world.service.WorldService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicWorldServiceImpl implements WorldService {

  private final WorldRepository worldRepository;
  private final UserRepository userRepository;
  private final AvatarRepository avatarRepository;
  private final FileStorageService fileStorageService;
  private final WorldLikeRepository worldLikeRepository;

  @Override
  @Transactional
  public WorldResponse createWorld(Long userId, WorldCreateRequest request) {
    log.info("[World] 생성 요청: userId={}, name={}", userId, request.name());

    User user = userRepository.findById(userId).orElseThrow(
        () -> new CustomException(ErrorCode.USER_NOT_FOUND));

    long worldCount = worldRepository.countByCreator(user);
    if (worldCount >= 2) {
      throw new CustomException(ErrorCode.WORLD_LIMIT_EXCEEDED);
    }

    World world = World.builder()
        .name(request.name())
        .description(request.description())
        .genre(request.genre())
        .creator(user)
        .build();

    World saved = worldRepository.save(world);

    log.info("[World] 생성 완료: worldId={}, userId={}", saved.getId(), userId);

    return toResponse(saved, userId);
  }

  @Override
  @Transactional
  public WorldResponse updateCoverImage(Long userId, Long worldId, MultipartFile coverImage) {
    log.info("[World] 수정 요청: userId={}, worldId={}", userId, worldId);

    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    if (!world.getCreator().getId().equals(userId)) {
      throw new CustomException(ErrorCode.WORLD_FORBIDDEN);
    }

    String coverImageUrl = fileStorageService.store(coverImage, "worlds");
    world.changeCoverImage(coverImageUrl);

    log.info("[World] 수정 완료: worldId={}", worldId);

    return toResponse(world, userId);
  }

  @Override
  @Transactional
  public WorldResponse updateProfileImage(Long userId, Long worldId, MultipartFile profileImage) {
    log.info("[World] 프로필 이미지 수정 요청: userId={}, worldId={}", userId, worldId);

    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    if (!world.getCreator().getId().equals(userId)) {
      throw new CustomException(ErrorCode.WORLD_FORBIDDEN);
    }

    String profileImageUrl = fileStorageService.store(profileImage, "worlds");
    world.changeProfileImage(profileImageUrl);

    log.info("[World] 프로필 이미지 수정 완료: worldId={}", worldId);

    return toResponse(world, userId);
  }

  @Override
  public WorldListResponse getWorldList(int page, int size) {
    PageRequest pageable = PageRequest.of(page, size);
    Page<World> worldPage = worldRepository.findAll(pageable);

    List<WorldResponse> worldResponses = worldPage.getContent().stream()
        .map(world -> toResponse(world, null))
        .toList();

    return new WorldListResponse(worldResponses, worldPage.getTotalElements(), page);
  }

  @Override
  public WorldResponse getWorld(Long worldId, Long userId) {
    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    return toResponse(world, userId);
  }

  @Override
  @Transactional
  public WorldResponse updateWorld(Long userId, Long worldId, WorldUpdateRequest request) {
    log.info("[World] 수정 요청: userId={}, worldId={}", userId, worldId);

    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    if (!world.getCreator().getId().equals(userId)) {
      throw new CustomException(ErrorCode.WORLD_FORBIDDEN);
    }

    world.update(request.name(), request.description(), request.genre());

    log.info("[World] 수정 완료: worldId={}", worldId);

    return toResponse(world, userId);
  }

  @Override
  @Transactional
  public void deleteWorld(Long userId, Long worldId) {
    log.info("[World] 삭제 요청: userId={}, worldId={}", userId, worldId);

    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    if (!world.getCreator().getId().equals(userId)) {
      throw new CustomException(ErrorCode.WORLD_FORBIDDEN);
    }

    long avatarCount = avatarRepository.countByWorld(world);
    if (avatarCount > 0) {
      throw new CustomException(ErrorCode.WORLD_HAS_AVATARS);
    }

    worldRepository.delete(world);

    log.info("[World] 삭제 완료: worldId={}, userId={}", worldId, userId);
  }

  private WorldResponse toResponse(World world, Long userId) {
    long population = avatarRepository.countByWorld(world);
    long likeCount = worldLikeRepository.countByWorld(world);

    boolean liked = false;
    if (userId != null) {
      Avatar viewerAvatar = userRepository.findById(userId)
          .map(User::getActiveAvatar)
          .orElse(null);
      if (viewerAvatar != null) {
        liked = worldLikeRepository.findByWorldAndAvatar(world, viewerAvatar).isPresent();
      }
    }

    return WorldResponse.from(world, population, likeCount, liked);
  }
}