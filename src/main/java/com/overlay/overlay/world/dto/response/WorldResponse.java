package com.overlay.overlay.world.dto.response;

import com.overlay.overlay.world.entity.World;
import java.time.LocalDateTime;

public record WorldResponse(
    Long worldId,
    String name,
    String description,
    String genre,
    String coverImageUrl,
    String profileImageUrl,
    Long creatorId,
    long population,
    long likeCount,
    boolean liked,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
  public static WorldResponse from(
      World world, long population, long likeCount, boolean liked) {
    return new WorldResponse(
        world.getId(),
        world.getName(),
        world.getDescription(),
        world.getGenre(),
        world.getCoverImageUrl(),
        world.getProfileImageUrl(),
        world.getCreator().getId(),
        population,
        likeCount,
        liked,
        world.getCreatedAt(),
        world.getUpdatedAt()
    );
  }
}