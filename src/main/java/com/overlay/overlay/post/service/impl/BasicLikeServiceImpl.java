package com.overlay.overlay.post.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.dto.response.LikeResponse;
import com.overlay.overlay.post.dto.response.LikedAvatarResponse;
import com.overlay.overlay.post.entity.Like;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.LikeRepository;
import com.overlay.overlay.post.repository.PostRepository;
import com.overlay.overlay.post.service.LikeService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicLikeServiceImpl implements LikeService {

  private final LikeRepository likeRepository;
  private final PostRepository postRepository;
  private final UserRepository userRepository;
  private final AffinityService affinityService;

  @Override
  @Transactional
  public LikeResponse toggleLike(Long userId, Long postId) {
    log.info("[Like] 토글 요청: userId={}, postId={}", userId, postId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    Optional<Like> existingLike = likeRepository.findByPostAndAvatar(post, avatar);

    boolean liked;
    if (existingLike.isPresent()) {
      likeRepository.delete(existingLike.get());
      liked = false;
    } else {
      Like like = Like.builder()
          .post(post)
          .avatar(avatar)
          .build();
      likeRepository.save(like);
      liked = true;

      affinityService.recordLike(avatar.getId(), post.getAvatar().getId(), post.getId());

    }

    long likeCount = likeRepository.countByPost(post);

    log.info("[Like] 토글 완료: postId={}, liked={}, likeCount={}", postId, liked, likeCount);

    return LikeResponse.of(liked, likeCount);
  }

  @Override
  public List<LikedAvatarResponse> getLikedAvatars(Long postId) {
    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    return likeRepository.findByPostWithAvatarAndWorld(post).stream()
        .map(like -> LikedAvatarResponse.from(like.getAvatar()))
        .toList();
  }
}