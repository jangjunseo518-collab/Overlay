package com.overlay.overlay.post.service;

import com.overlay.overlay.post.dto.response.CommentResponse;
import java.util.List;

public interface CommentService {

  CommentResponse createComment(Long userId, Long postId, Long parentCommentId, String content);

  List<CommentResponse> getComments(Long postId, Long userId);

  CommentResponse updateComment(Long userId, Long commentId, String content);

  void deleteComment(Long userId, Long commentId);

}