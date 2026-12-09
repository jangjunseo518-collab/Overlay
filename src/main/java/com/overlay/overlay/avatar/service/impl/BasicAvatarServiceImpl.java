package com.overlay.overlay.avatar.service.impl;

import com.overlay.overlay.avatar.dto.request.AvatarUpdateRequest;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.FollowRepository;
import com.overlay.overlay.avatar.service.AvatarService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.global.file.FileStorageService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicAvatarServiceImpl implements AvatarService {

  private static final Long DEFAULT_WORLD_ID = 1L;

  private final AvatarRepository avatarRepository;
  private final UserRepository userRepository;
  private final WorldRepository worldRepository;
  private final FileStorageService fileStorageService;
  private final FollowRepository followRepository;

  @Override
  @Transactional
  public AvatarResponse createAvatar(Long userId, String name, Long worldId, String bio, MultipartFile profileImage) {
    log.info("[Avatar] 생성 요청: userId={}, name={}, worldId={}", userId, name, worldId);

    User user = userRepository.findById(userId).orElseThrow(
        () -> new CustomException(ErrorCode.USER_NOT_FOUND)
    );

    if (name == null || name.isBlank()) {
      throw new CustomException(ErrorCode.INVALID_AVATAR_NAME);
    }
    if (name.length() > 30) {
      throw new CustomException(ErrorCode.AVATAR_NAME_TOO_LONG);
    }
    if (bio != null && bio.length() > 500) {
      throw new CustomException(ErrorCode.AVATAR_BIO_TOO_LONG);
    }

    long avatarCount = avatarRepository.countByUser(user);
    if (avatarCount >= 2) {
      throw new CustomException(ErrorCode.AVATAR_LIMIT_EXCEEDED);
    }

    Long resolvedWorldId = (worldId != null) ? worldId : DEFAULT_WORLD_ID;

    World world = worldRepository.findById(resolvedWorldId).orElseThrow(
        () -> new CustomException(ErrorCode.WORLD_NOT_FOUND)
    );

    String profileImageUrl = fileStorageService.store(profileImage, "avatars");

    Avatar avatar = Avatar.builder()
        .user(user)
        .world(world)
        .name(name)
        .bio(bio)
        .profileImageUrl(profileImageUrl)
        .build();

    Avatar saved = avatarRepository.save(avatar);
    user.changeActiveAvatar(saved);

    log.info("[Avatar] 생성 완료: avatarId={}, userId={}", saved.getId(), userId);

    return toResponse(saved, null);
  }

  @Override
  public AvatarResponse getAvatar(Long avatarId, Long viewerUserId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    return toResponse(avatar, viewerUserId);
  }

  @Override
  @Transactional
  public AvatarResponse updateAvatar(Long userId, Long avatarId, AvatarUpdateRequest request) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }

    avatar.update(request.name(), request.bio());

    return toResponse(avatar, userId);
  }

  @Override
  @Transactional
  public AvatarResponse updateProfileImage(Long userId, Long avatarId, MultipartFile profileImage) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }

    String profileImageUrl = fileStorageService.store(profileImage, "avatars");
    avatar.changeProfileImage(profileImageUrl);

    return toResponse(avatar, userId);
  }

  @Override
  @Transactional
  public void deleteAvatar(Long userId, Long avatarId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }

    User user = avatar.getUser();
    boolean wasActive = user.getActiveAvatar() != null
        && user.getActiveAvatar().getId().equals(avatarId);

    // 삭제 전에 미리 조회: 남은 캐릭터 중 id가 가장 낮은 것 (삭제 후 자동 전환 대상)
    Avatar nextActiveAvatar = wasActive
        ? avatarRepository.findFirstByUserAndIdNotOrderByIdAsc(user, avatarId).orElse(null)
        : null;

    if (wasActive) {
      user.changeActiveAvatar(null);   // ← 삭제 전에 명시적으로 해제
    }

    avatarRepository.delete(avatar);

    if (wasActive && nextActiveAvatar != null) {
      user.changeActiveAvatar(nextActiveAvatar);
      log.info("[Avatar] 삭제 후 활성 캐릭터 자동 전환: userId={}, newActiveAvatarId={}",
          userId, nextActiveAvatar.getId());
    }
  }
  @Override
  public List<AvatarResponse> getMyAvatars(Long userId) {
    log.info("[Avatar] 내 캐릭터 목록 조회 요청: userId={}", userId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    List<Avatar> avatars = avatarRepository.findByUser(user);

    return avatars.stream()
        .map(avatar -> toResponse(avatar, userId))
        .toList();
  }

  @Override
  public List<AvatarResponse> getAvatarsByWorld(Long worldId) {
    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    List<Avatar> avatars = avatarRepository.findByWorld(world);

    return avatars.stream()
        .map(avatar -> toResponse(avatar, null))
        .toList();
  }
  @Override
  @Transactional
  public AvatarResponse changeWorld(Long userId, Long newWorldId) {
    log.info("[Avatar] 세계관 이주 요청: userId={}, newWorldId={}", userId, newWorldId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    World newWorld = worldRepository.findById(newWorldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    avatar.changeWorld(newWorld);

    log.info("[Avatar] 세계관 이주 완료: avatarId={}, newWorldId={}", avatar.getId(), newWorldId);

    return toResponse(avatar, userId);
  }

  @Override
  @Transactional
  public AvatarResponse deleteProfileImage(Long userId, Long avatarId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }

    avatar.changeProfileImage(null);

    return toResponse(avatar, userId);
  }

  private AvatarResponse toResponse(Avatar avatar, Long viewerUserId) {
    long followerCount = followRepository.countByFollowing(avatar);
    long followingCount = followRepository.countByFollower(avatar);

    boolean isFollowing = false;
    if (viewerUserId != null) {
      Avatar viewerAvatar = userRepository.findById(viewerUserId)
          .map(User::getActiveAvatar)
          .orElse(null);
      if (viewerAvatar != null) {
        isFollowing = followRepository.findByFollowerAndFollowing(viewerAvatar, avatar).isPresent();
      }
    }

    return AvatarResponse.from(avatar, followerCount, followingCount, isFollowing);
  }
}