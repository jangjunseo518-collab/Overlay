package com.overlay.overlay.world.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.entity.WorldLike;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorldLikeRepository extends JpaRepository<WorldLike, Long> {

  Optional<WorldLike> findByWorldAndAvatar(World world, Avatar avatar);

  long countByWorld(World world);

}