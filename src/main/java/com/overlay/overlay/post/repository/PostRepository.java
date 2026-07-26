package com.overlay.overlay.post.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.world.entity.World;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRepository extends JpaRepository<Post, Long> {

  List<Post> findAllByOrderByCreatedAtDesc();

  List<Post> findByAvatarWorldOrderByCreatedAtDesc(World world);

  List<Post> findByAvatarOrderByCreatedAtDesc(Avatar avatar);


}
