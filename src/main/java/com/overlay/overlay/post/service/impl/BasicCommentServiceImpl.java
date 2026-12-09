package com.overlay.overlay.post.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.dto.response.CommentResponse;
import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.CommentLikeRepository;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.repository.PostRepository;
import com.overlay.overlay.post.service.CommentService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicCommentServiceImpl implements CommentService {

  private final CommentRepository commentRepository;
  private final PostRepository postRepository;
  private final UserRepository userRepository;
  private final CommentLikeRepository commentLikeRepository;
  private final AffinityService affinityService;

  @Override
  @Transactional
  public CommentResponse createComment(Long userId, Long postId, Long parentCommentId, String content) {
    log.info("[Comment] 생성 요청: userId={}, postId={}, parentCommentId={}", userId, postId, parentCommentId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    Comment parentComment = null;
    if (parentCommentId != null) {
      parentComment = commentRepository.findById(parentCommentId)
          .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));
    }

    Comment comment = Comment.builder()
        .post(post)
        .avatar(avatar)
        .parentComment(parentComment)
        .content(content)
        .build();

    Comment saved = commentRepository.save(comment);

    // 봇 댓글에 답글을 달면 그 봇에게, 봇 글에 댓글을 달면 글쓴이 봇에게 호감도가 쌓인다
    if (parentComment != null) {
      affinityService.recordReply(avatar.getId(), parentComment.getAvatar().getId(), post.getId());
    } else {
      affinityService.recordComment(avatar.getId(), post.getAvatar().getId(), post.getId());
    }

    log.info("[Comment] 생성 완료: commentId={}, postId={}", saved.getId(), postId);

    return CommentResponse.from(saved, 0L, false, new ArrayList<>());
  }

  @Override
  public List<CommentResponse> getComments(Long postId, Long userId) {
    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    List<Comment> allComments = commentRepository.findByPostOrderByCreatedAtAsc(post);
    Avatar myAvatar = resolveActiveAvatar(userId);

    return buildCommentTree(allComments, myAvatar);
  }

  @Override
  @Transactional
  public CommentResponse updateComment(Long userId, Long commentId, String content) {
    log.info("[Comment] 수정 요청: userId={}, commentId={}", userId, commentId);

    Comment comment = commentRepository.findById(commentId)
        .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));

    if (!comment.getAvatar().getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.COMMENT_FORBIDDEN);
    }

    comment.update(content);

    Avatar myAvatar = resolveActiveAvatar(userId);
    CommentResponse response = toResponse(comment, myAvatar, new ArrayList<>());

    log.info("[Comment] 수정 완료: commentId={}", commentId);

    return response;
  }

  @Override
  @Transactional
  public void deleteComment(Long userId, Long commentId) {
    log.info("[Comment] 삭제 요청: userId={}, commentId={}", userId, commentId);

    Comment comment = commentRepository.findById(commentId)
        .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));

    if (!comment.getAvatar().getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.COMMENT_FORBIDDEN);
    }

    commentRepository.delete(comment);

    log.info("[Comment] 삭제 완료: commentId={}, userId={}", commentId, userId);
  }

  private Avatar resolveActiveAvatar(Long userId) {
    if (userId == null) {
      return null;
    }
    return userRepository.findById(userId)
        .map(User::getActiveAvatar)
        .orElse(null);
  }

  private List<CommentResponse> buildCommentTree(List<Comment> allComments, Avatar myAvatar) {
    Map<Long, List<Comment>> childrenByParentId = new HashMap<>();
    List<Comment> topLevelComments = new ArrayList<>();

    for (Comment comment : allComments) {
      if (comment.getParentComment() == null) {
        topLevelComments.add(comment);
      } else {
        childrenByParentId
            .computeIfAbsent(comment.getParentComment().getId(), k -> new ArrayList<>())
            .add(comment);
      }
    }

    return topLevelComments.stream()
        .map(comment -> toResponseWithReplies(comment, childrenByParentId, myAvatar))
        .toList();
  }

  private CommentResponse toResponseWithReplies(
      Comment comment, Map<Long, List<Comment>> childrenByParentId, Avatar myAvatar) {
    List<Comment> children = childrenByParentId.getOrDefault(comment.getId(), new ArrayList<>());

    List<CommentResponse> replies = children.stream()
        .map(child -> toResponseWithReplies(child, childrenByParentId, myAvatar))
        .toList();

    return toResponse(comment, myAvatar, replies);
  }

  private CommentResponse toResponse(Comment comment, Avatar myAvatar, List<CommentResponse> replies) {
    long likeCount = commentLikeRepository.countByComment(comment);
    boolean liked = myAvatar != null
        && commentLikeRepository.findByCommentAndAvatar(comment, myAvatar).isPresent();
    return CommentResponse.from(comment, likeCount, liked, replies);
  }
}