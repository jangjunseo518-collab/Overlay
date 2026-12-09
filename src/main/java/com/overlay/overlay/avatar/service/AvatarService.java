package com.overlay.overlay.avatar.service;

import com.overlay.overlay.avatar.dto.request.AvatarUpdateRequest;
import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface AvatarService {

  AvatarResponse createAvatar(Long userId, String name, Long worldId, String bio, MultipartFile profileImage);

  AvatarResponse getAvatar(Long avatarId, Long viewerUserId);

  AvatarResponse updateAvatar(Long userId, Long avatarId, AvatarUpdateRequest request);

  AvatarResponse updateProfileImage(Long userId, Long avatarId, MultipartFile profileImage);

  void deleteAvatar(Long userId, Long avatarId);

  List<AvatarResponse> getMyAvatars(Long userId);

  // 인터페이스
  List<AvatarResponse> getAvatarsByWorld(Long worldId);

  AvatarResponse changeWorld(Long userId, Long newWorldId);

  // AvatarService 인터페이스
  AvatarResponse deleteProfileImage(Long userId, Long avatarId);

}