package com.overlay.overlay.world.repository;

import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.world.entity.World;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorldRepository extends JpaRepository<World, Long> {

  long countByCreator(User creator);

  @Override
  Page<World> findAll(Pageable pageable);
}
