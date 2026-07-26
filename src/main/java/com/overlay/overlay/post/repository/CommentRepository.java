package com.overlay.overlay.post.repository;

import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {

  List<Comment> findByPostOrderByCreatedAtAsc(Post post);

  long countByParentComment(Comment parentComment);

}