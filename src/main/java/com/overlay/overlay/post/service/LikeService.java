package com.overlay.overlay.post.service;

import com.overlay.overlay.post.dto.response.LikeResponse;

public interface LikeService {

  LikeResponse toggleLike(Long userId, Long postId);

}