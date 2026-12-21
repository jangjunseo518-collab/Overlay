package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GamePlaceLink;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GamePlaceLinkRepository extends JpaRepository<GamePlaceLink, Long> {

  List<GamePlaceLink> findByFromPlaceIdIn(Collection<Long> fromPlaceIds);
}