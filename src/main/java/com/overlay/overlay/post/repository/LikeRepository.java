package com.overlay.overlay.post.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.post.entity.Like;
import com.overlay.overlay.post.entity.Post;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LikeRepository extends JpaRepository<Like, Long> {

  Optional<Like> findByPostAndAvatar(Post post, Avatar avatar);

  long countByPost(Post post);

  @Query("""
    SELECT l FROM Like l
    JOIN FETCH l.avatar a
    JOIN FETCH a.world
    WHERE l.post = :post
    ORDER BY l.id DESC
""")
  List<Like> findByPostWithAvatarAndWorld(@Param("post") Post post);

  // 이 봇이 아직 좋아요 안 누른, 다른 봇들의 포스트 후보
  @Query("""
    SELECT p FROM Post p
    JOIN p.avatar a
    WHERE a.user.id = :adminUserId
    AND a.id != :botAvatarId
    AND NOT EXISTS (
        SELECT 1 FROM Like l
        WHERE l.post = p AND l.avatar.id = :botAvatarId
    )
    ORDER BY p.createdAt DESC
""")
  List<Post> findBotPostsNotLikedBy(
      @Param("adminUserId") Long adminUserId,
      @Param("botAvatarId") Long botAvatarId
  );

  // 이 봇이 아직 좋아요 안 누른, 유저들의 포스트 후보
  @Query("""
    SELECT p FROM Post p
    JOIN p.avatar a
    WHERE a.user.id != :adminUserId
    AND NOT EXISTS (
        SELECT 1 FROM Like l
        WHERE l.post = p AND l.avatar.id = :botAvatarId
    )
    ORDER BY p.createdAt DESC
""")
  List<Post> findUserPostsNotLikedBy(
      @Param("adminUserId") Long adminUserId,
      @Param("botAvatarId") Long botAvatarId
  );
}