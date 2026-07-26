package com.overlay.overlay.post.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.dto.response.CommentLikeResponse;
import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.CommentLike;
import com.overlay.overlay.post.repository.CommentLikeRepository;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.service.CommentLikeService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicCommentLikeServiceImpl implements CommentLikeService {

  private final CommentLikeRepository commentLikeRepository;
  private final CommentRepository commentRepository;
  private final UserRepository userRepository;

  @Override
  @Transactional
  public CommentLikeResponse toggleLike(Long userId, Long commentId) {
    log.info("[CommentLike] 토글 요청: userId={}, commentId={}", userId, commentId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    Comment comment = commentRepository.findById(commentId)
        .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));

    Optional<CommentLike> existingLike = commentLikeRepository.findByCommentAndAvatar(comment, avatar);

    boolean liked;
    if (existingLike.isPresent()) {
      commentLikeRepository.delete(existingLike.get());
      liked = false;
    } else {
      CommentLike like = CommentLike.builder()
          .comment(comment)
          .avatar(avatar)
          .build();
      commentLikeRepository.save(like);
      liked = true;
    }

    long likeCount = commentLikeRepository.countByComment(comment);

    log.info("[CommentLike] 토글 완료: commentId={}, liked={}, likeCount={}", commentId, liked, likeCount);

    return CommentLikeResponse.of(liked, likeCount);
  }
}