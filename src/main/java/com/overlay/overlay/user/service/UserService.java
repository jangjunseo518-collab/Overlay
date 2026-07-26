package com.overlay.overlay.user.service;

import com.overlay.overlay.avatar.dto.response.AvatarResponse;
import com.overlay.overlay.user.dto.response.UserResponse;
import com.overlay.overlay.user.entity.User;

public interface UserService {
  User signUp(String email, String password, String nickname);
  AvatarResponse getActiveAvatar(Long userId);
  void changeActiveAvatar(Long userId, Long avatarId);
  void deleteAccount(Long userId, String password);
  UserResponse getMe(Long userId);
}