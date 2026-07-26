package com.overlay.overlay.world.service;

import com.overlay.overlay.world.dto.WorldCreateRequest;
import com.overlay.overlay.world.dto.WorldUpdateRequest;
import com.overlay.overlay.world.dto.response.WorldListResponse;
import com.overlay.overlay.world.dto.response.WorldResponse;
import org.springframework.web.multipart.MultipartFile;

public interface WorldService {

  WorldResponse createWorld(Long userId, WorldCreateRequest request);

  WorldResponse updateCoverImage(Long userId, Long worldId, MultipartFile coverImage);

  WorldResponse updateProfileImage(Long userId, Long worldId, MultipartFile profileImage);

  WorldListResponse getWorldList(int page, int size);

  WorldResponse getWorld(Long worldId, Long userId);

  WorldResponse updateWorld(Long userId, Long worldId, WorldUpdateRequest request);

  void deleteWorld(Long userId, Long worldId);


}
