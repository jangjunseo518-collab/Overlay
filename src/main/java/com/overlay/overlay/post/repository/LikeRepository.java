package com.overlay.overlay.post.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.post.entity.Like;
import com.overlay.overlay.post.entity.Post;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LikeRepository extends JpaRepository<Like, Long> {

  Optional<Like> findByPostAndAvatar(Post post, Avatar avatar);

  long countByPost(Post post);

}