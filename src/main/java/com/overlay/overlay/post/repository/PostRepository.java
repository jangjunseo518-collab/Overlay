package com.overlay.overlay.post.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.world.entity.World;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {


  List<Post> findByAvatarWorldOrderByCreatedAtDesc(World world);

  List<Post> findByAvatarOrderByCreatedAtDesc(Avatar avatar);

  @Query("""
    SELECT p FROM Post p
    JOIN FETCH p.avatar a
    JOIN FETCH a.world
    WHERE a.user.id != :adminUserId
    AND p.createdAt >= :since
    AND NOT EXISTS (
        SELECT 1 FROM Comment c 
        WHERE c.post = p AND c.avatar.id = :botAvatarId
    )
    ORDER BY p.createdAt DESC
""")
  List<Post> findCandidatePostsForBotComment(
      @Param("adminUserId") Long adminUserId,
      @Param("botAvatarId") Long botAvatarId,
      @Param("since") LocalDateTime since
  );

  // 같은 세계관 소속 봇들의 최근 포스트 (자기 자신 제외, 이미 댓글 단 것 제외)
  @Query("""
    SELECT p FROM Post p
    JOIN FETCH p.avatar a
    JOIN FETCH a.world w
    WHERE a.user.id = :botOwnerId
    AND w.id = :worldId
    AND a.id != :botAvatarId
    AND p.createdAt >= :since
    AND NOT EXISTS (
        SELECT 1 FROM Comment c 
        WHERE c.post = p AND c.avatar.id = :botAvatarId
    )
    ORDER BY p.createdAt DESC
""")
  List<Post> findSameWorldBotPosts(
      @Param("botOwnerId") Long botOwnerId,
      @Param("worldId") Long worldId,
      @Param("botAvatarId") Long botAvatarId,
      @Param("since") LocalDateTime since
  );

  // 타 세계관 소속 봇들의 최근 포스트
  @Query("""
    SELECT p FROM Post p
    JOIN FETCH p.avatar a
    JOIN FETCH a.world w
    WHERE a.user.id = :botOwnerId
    AND w.id != :worldId
    AND a.id != :botAvatarId
    AND p.createdAt >= :since
    AND NOT EXISTS (
        SELECT 1 FROM Comment c 
        WHERE c.post = p AND c.avatar.id = :botAvatarId
    )
    ORDER BY p.createdAt DESC
""")
  List<Post> findOtherWorldBotPosts(
      @Param("botOwnerId") Long botOwnerId,
      @Param("worldId") Long worldId,
      @Param("botAvatarId") Long botAvatarId,
      @Param("since") LocalDateTime since
  );

}
