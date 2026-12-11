package com.overlay.overlay.post.repository;

import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentRepository extends JpaRepository<Comment, Long> {

  List<Comment> findByPostOrderByCreatedAtAsc(Post post);


  // 유저가 단 댓글 중, 아직 이 봇이 답글 안 단 가장 최신 것
  // 1) 이 봇이 쓴 글에 달린 댓글
  // 2) 유저가 쓴 글에서, 이 봇이 쓴 댓글에 유저가 단 답글
  @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.avatar a
    JOIN c.post p
    LEFT JOIN c.parentComment pc
    WHERE c.avatar.id != :botAvatarId
    AND a.user.id != :adminUserId
    AND (
        p.avatar.id = :botAvatarId
        OR (pc.avatar.id = :botAvatarId AND p.avatar.user.id != :adminUserId)
    )
    AND NOT EXISTS (
        SELECT 1 FROM Comment r
        WHERE r.parentComment = c AND r.avatar.id = :botAvatarId
    )
    ORDER BY c.createdAt DESC
""")
  List<Comment> findLatestUnansweredUserComments(
      @Param("botAvatarId") Long botAvatarId,
      @Param("adminUserId") Long adminUserId
  );

  // 봇이 단 댓글 중, 아직 이 봇이 답글 안 단 가장 최신 것
  @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.avatar a
    JOIN c.post p
    WHERE p.avatar.id = :botAvatarId
    AND c.avatar.id != :botAvatarId
    AND a.user.id = :adminUserId
    AND NOT EXISTS (
        SELECT 1 FROM Comment r 
        WHERE r.parentComment = c AND r.avatar.id = :botAvatarId
    )
    ORDER BY c.createdAt DESC
""")
  List<Comment> findLatestUnansweredBotComments(
      @Param("botAvatarId") Long botAvatarId,
      @Param("adminUserId") Long adminUserId
  );

}