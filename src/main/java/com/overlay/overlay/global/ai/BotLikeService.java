package com.overlay.overlay.global.ai;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.entity.Like;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.LikeRepository;
import java.util.List;
import java.util.Random;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotLikeService {

  private static final Long ADMIN_USER_ID = 1000L;
  private static final double BOT_LIKE_PROBABILITY = 0.5;

  private final AvatarRepository avatarRepository;
  private final LikeRepository likeRepository;
  private final Random random = new Random();

  @Transactional
  public void tryLikeBotPost(Long botAvatarId) {
    boolean willLike = random.nextDouble() < BOT_LIKE_PROBABILITY;

    if (!willLike) {
      log.info("[BotLike] 확률에 의해 봇 포스트 좋아요 스킵: botAvatarId={}", botAvatarId);
      return;
    }

    List<Post> candidates = likeRepository.findBotPostsNotLikedBy(ADMIN_USER_ID, botAvatarId);

    if (candidates.isEmpty()) {
      log.info("[BotLike] 좋아요 누를 봇 포스트 후보 없음: botAvatarId={}", botAvatarId);
      return;
    }

    Post target = candidates.get(random.nextInt(Math.min(candidates.size(), 10)));
    saveLike(botAvatarId, target);

    log.info("[BotLike] 봇 포스트 좋아요 완료: botAvatarId={}, postId={}", botAvatarId, target.getId());
  }

  @Transactional
  public void likeUserPost(Long botAvatarId) {
    List<Post> candidates = likeRepository.findUserPostsNotLikedBy(ADMIN_USER_ID, botAvatarId);

    if (candidates.isEmpty()) {
      log.info("[BotLike] 좋아요 누를 유저 포스트 후보 없음: botAvatarId={}", botAvatarId);
      return;
    }

    Post target = candidates.get(random.nextInt(Math.min(candidates.size(), 10)));
    saveLike(botAvatarId, target);

    log.info("[BotLike] 유저 포스트 좋아요 완료: botAvatarId={}, postId={}", botAvatarId, target.getId());
  }

  private void saveLike(Long botAvatarId, Post post) {
    Avatar avatar = avatarRepository.findById(botAvatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    Like like = Like.builder()
        .post(post)
        .avatar(avatar)
        .build();

    likeRepository.save(like);
  }
}