package com.overlay.overlay.post.service;

import com.overlay.overlay.post.dto.response.LikeResponse;
import com.overlay.overlay.post.dto.response.LikedAvatarResponse;
import java.util.List;

public interface LikeService {

  LikeResponse toggleLike(Long userId, Long postId);

  List<LikedAvatarResponse> getLikedAvatars(Long postId);

}