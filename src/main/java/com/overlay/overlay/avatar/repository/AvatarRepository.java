package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.world.entity.World;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvatarRepository extends JpaRepository<Avatar, Long> {

  long countByUser(User user);
  List<Avatar> findByWorld(World world);

  long countByWorld(World world);

  List<Avatar> findByUser(User user);

  // 특정 아바타를 제외하고, id가 가장 낮은 아바타 1개 조회 (캐릭터 삭제 후 자동 전환용)
  Optional<Avatar> findFirstByUserAndIdNotOrderByIdAsc(User user, Long excludedAvatarId);

}