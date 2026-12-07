package com.overlay.overlay.global.ai;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.repository.PostRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotCommentService {

  private static final Long ADMIN_USER_ID = 1000L;

  private final AvatarRepository avatarRepository;
  private final PostRepository postRepository;
  private final CommentRepository commentRepository;
  private final BotPersonaProvider botPersonaProvider; // 캐릭터별 프롬프트/생성기 제공자
  private final Random random = new Random();

  // 첫 글 인사: 봇 댓글이 하나도 없는 캐릭터의 첫 글 중 가장 오래된 글에 인사
  // true: 인사함, false: 인사할 첫 글 없음
  @Transactional
  public boolean greetFirstPost(Long botAvatarId) {
    List<Post> firstPosts = postRepository.findFirstPostsWithoutBotComment(
        ADMIN_USER_ID, PageRequest.of(0, 1));

    if (firstPosts.isEmpty()) {
      return false;
    }

    Post target = firstPosts.get(0);

    String prompt = botPersonaProvider.buildFirstPostGreetingPrompt(botAvatarId, target);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, target, null, content);

    log.info("[BotComment] 첫 글 인사 완료: botAvatarId={}, postId={}", botAvatarId, target.getId());
    return true;
  }

  @Transactional
  public boolean createUserPostComment(Long botAvatarId) {
    if (greetFirstPost(botAvatarId)) {
      return true;
    }

    LocalDateTime since = LocalDateTime.now().minusHours(24);
    List<Post> candidates = postRepository.findCandidatePostsForBotComment(
        ADMIN_USER_ID, botAvatarId, since);

    if (candidates.isEmpty()) {
      log.info("[BotComment] 최근 24시간 내 댓글 달 유저 포스트 없음: botAvatarId={}", botAvatarId);
      return false;
    }

    Post target = pickFromLatest(candidates);

    String prompt = botPersonaProvider.buildUserCommentPrompt(botAvatarId, target);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, target, null, content);

    log.info("[BotComment] 유저 포스트 댓글 생성 완료: botAvatarId={}, postId={}", botAvatarId, target.getId());
    return true;
  }

  @Transactional
  public boolean createBotComment(Long botAvatarId, Long worldId) {
    boolean sameWorld = decideSameWorld(botAvatarId);
    LocalDateTime since = LocalDateTime.now().minusHours(24);

    List<Post> candidates = sameWorld
        ? postRepository.findSameWorldBotPosts(ADMIN_USER_ID, worldId, botAvatarId, since)
        : postRepository.findOtherWorldBotPosts(ADMIN_USER_ID, worldId, botAvatarId, since);

    if (candidates.isEmpty()) {
      log.info("[BotComment] 최근 24시간 내 댓글 달 봇 포스트 없음: botAvatarId={}", botAvatarId);
      return false;
    }

    Post target = pickFromLatest(candidates);

    String prompt = botPersonaProvider.buildBotCommentPrompt(botAvatarId, target);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, target, null, content);

    log.info("[BotComment] 봇 간 댓글 생성 완료: botAvatarId={}, postId={}", botAvatarId, target.getId());
    return true;
  }

  @Transactional
  public void createReplyToUser(Long botAvatarId) {
    List<Comment> candidates = commentRepository.findLatestUnansweredUserComments(botAvatarId, ADMIN_USER_ID);

    if (candidates.isEmpty()) {
      log.info("[BotComment] 유저 댓글에 대한 답글 대상 없음: botAvatarId={}", botAvatarId);
      return;
    }

    Comment targetComment = candidates.get(0);
    Post targetPost = targetComment.getPost();

    String prompt = botPersonaProvider.buildReplyPrompt(botAvatarId, targetPost, targetComment);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, targetPost, targetComment, content);

    log.info("[BotComment] 유저 댓글 답글 생성 완료: botAvatarId={}, commentId={}", botAvatarId, targetComment.getId());
  }

  @Transactional
  public void createReplyToBot(Long botAvatarId) {
    List<Comment> candidates = commentRepository.findLatestUnansweredBotComments(botAvatarId, ADMIN_USER_ID);

    if (candidates.isEmpty()) {
      log.info("[BotComment] 봇 댓글에 대한 답글 대상 없음: botAvatarId={}", botAvatarId);
      return;
    }

    Comment targetComment = candidates.get(0);
    Post targetPost = targetComment.getPost();

    String prompt = botPersonaProvider.buildReplyPrompt(botAvatarId, targetPost, targetComment);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, targetPost, targetComment, content);

    log.info("[BotComment] 봇 댓글 답글 생성 완료: botAvatarId={}, commentId={}", botAvatarId, targetComment.getId());
  }

  private boolean decideSameWorld(Long botAvatarId) {
    boolean isTraveler = botAvatarId.equals(1001L) || botAvatarId.equals(1002L); // 녹스, 멜로
    double threshold = isTraveler ? 0.5 : 0.6;
    return random.nextDouble() < threshold;
  }

  private void saveComment(Long botAvatarId, Post post, Comment parentComment, String content) {
    Avatar avatar = avatarRepository.findById(botAvatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    Comment comment = Comment.builder()
        .post(post)
        .avatar(avatar)
        .parentComment(parentComment)
        .content(content)
        .build();

    commentRepository.save(comment);
  }

  private static final int LATEST_POOL_SIZE = 3;

  // 후보는 최신순 정렬이라 앞쪽 N개 중 무작위로 고른다
  private Post pickFromLatest(List<Post> candidates) {
    int pool = Math.min(candidates.size(), LATEST_POOL_SIZE);
    return candidates.get(random.nextInt(pool));
  }
}