package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.world.entity.World;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvatarRepository extends JpaRepository<Avatar, Long> {

  long countByUser(User user);
  List<Avatar> findByWorld(World world);

  long countByWorld(World world);

  List<Avatar> findByUser(User user);


}
