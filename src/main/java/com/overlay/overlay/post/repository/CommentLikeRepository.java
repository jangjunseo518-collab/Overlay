package com.overlay.overlay.post.repository;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.CommentLike;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

  Optional<CommentLike> findByCommentAndAvatar(Comment comment, Avatar avatar);

  long countByComment(Comment comment);

}