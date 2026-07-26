package com.overlay.overlay.post.service;

import com.overlay.overlay.post.dto.response.CommentLikeResponse;

public interface CommentLikeService {

  CommentLikeResponse toggleLike(Long userId, Long commentId);

}