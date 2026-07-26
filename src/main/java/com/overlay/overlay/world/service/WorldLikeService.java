package com.overlay.overlay.world.service;

import com.overlay.overlay.world.dto.response.WorldLikeResponse;

public interface WorldLikeService {

  WorldLikeResponse toggleLike(Long userId, Long worldId);

}