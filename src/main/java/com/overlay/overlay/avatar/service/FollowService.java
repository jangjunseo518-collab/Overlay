package com.overlay.overlay.avatar.service;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.avatar.dto.response.FollowResponse;
import java.util.List;

public interface FollowService {
  FollowResponse toggleFollow(Long userId, Long targetAvatarId);
  List<AvatarResponse> getFollowers(Long avatarId);
  List<AvatarResponse> getFollowings(Long avatarId);
}