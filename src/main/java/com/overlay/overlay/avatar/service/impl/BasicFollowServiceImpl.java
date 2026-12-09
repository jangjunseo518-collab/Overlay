package com.overlay.overlay.avatar.service.impl;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.Follow;
import com.overlay.overlay.avatar.dto.response.FollowResponse;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.FollowRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.avatar.service.AvatarService;
import com.overlay.overlay.avatar.service.FollowService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicFollowServiceImpl implements FollowService {

  private final FollowRepository followRepository;
  private final AvatarRepository avatarRepository;
  private final UserRepository userRepository;
  private final AvatarService avatarService;
  private final AffinityService affinityService;

  @Override
  @Transactional
  public FollowResponse toggleFollow(Long userId, Long targetAvatarId) {
    log.info("[Follow] 토글 요청: userId={}, targetAvatarId={}", userId, targetAvatarId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar myAvatar = user.getActiveAvatar();
    if (myAvatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    Avatar targetAvatar = avatarRepository.findById(targetAvatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    if (myAvatar.getId().equals(targetAvatar.getId())) {
      throw new CustomException(ErrorCode.CANNOT_FOLLOW_SELF);
    }

    Optional<Follow> existingFollow = followRepository.findByFollowerAndFollowing(myAvatar, targetAvatar);

    boolean following;
    if (existingFollow.isPresent()) {
      followRepository.delete(existingFollow.get());
      following = false;
    } else {
      Follow follow = Follow.builder()
          .follower(myAvatar)
          .following(targetAvatar)
          .build();

      followRepository.save(follow);
      affinityService.recordFollow(myAvatar.getId(), targetAvatar.getId());
      following = true;
    }

    long followerCount = followRepository.countByFollowing(targetAvatar);

    log.info("[Follow] 토글 완료: targetAvatarId={}, following={}, followerCount={}",
        targetAvatarId, following, followerCount);

    return FollowResponse.of(following, followerCount);
  }

  @Override
  public List<AvatarResponse> getFollowers(Long avatarId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    List<Follow> follows = followRepository.findByFollowing(avatar);

    return follows.stream()
        .map(follow -> avatarService.getAvatar(follow.getFollower().getId(), null))
        .toList();
  }

  @Override
  public List<AvatarResponse> getFollowings(Long avatarId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    List<Follow> follows = followRepository.findByFollower(avatar);

    return follows.stream()
        .map(follow -> avatarService.getAvatar(follow.getFollowing().getId(), null))
        .toList();
  }
}