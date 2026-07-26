package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.Follow;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FollowRepository extends JpaRepository<Follow, Long> {

  Optional<Follow> findByFollowerAndFollowing(Avatar follower, Avatar following);

  long countByFollowing(Avatar following);

  long countByFollower(Avatar follower);

  List<Follow> findByFollowing(Avatar following);
  List<Follow> findByFollower(Avatar follower);

}