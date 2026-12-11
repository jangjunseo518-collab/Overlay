package com.overlay.overlay.global.ai;

import com.overlay.overlay.avatar.entity.AffinityLevel;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.BotNote;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotNoteRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.entity.Comment;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.repository.PostRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
  private final BotNoteRepository botNoteRepository;
  private final AffinityService affinityService;
  private final Random random = new Random();

  // 공개 글/댓글에서 사용자 소개글을 떠올릴 확률. 0점일 때 20%에서 시작해
  // 10점마다 5%p씩 오르고, 100점에서 70%로 멈춘다
  private static final double NOTE_RATE_MIN = 0.2;
  private static final double NOTE_RATE_MAX = 0.7;
  private static final int NOTE_RATE_STEP_SCORE = 10;

  private static final int PROFILE_MAX_LENGTH = 150;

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

    String profileContext = profileContextAll(target.getAvatar());
    String prompt = botPersonaProvider.buildFirstPostGreetingPrompt(
        botAvatarId, target, profileContext);

    log.info("[BotComment] (임시) 첫글 인사 프롬프트:\n{}", prompt);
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

    Long userAvatarId = target.getAvatar().getId();
    int score = affinityService.getScore(userAvatarId, botAvatarId);
    AffinityLevel level = AffinityLevel.of(score);
    String partnerNote = pickPublicNote(userAvatarId, botAvatarId, score);
    String profileContext = profileContextAll(target.getAvatar());
    String prompt = botPersonaProvider.buildUserCommentPrompt(
        botAvatarId, target, partnerNote, profileContext, level);
    log.info("[BotComment] (임시) 프롬프트:\n{}", prompt);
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
    List<Comment> candidates = commentRepository.findLatestUnansweredUserComments(
        botAvatarId, ADMIN_USER_ID);

    if (candidates.isEmpty()) {
      log.info("[BotComment] 유저 댓글에 대한 답글 대상 없음: botAvatarId={}", botAvatarId);
      return;
    }

    Comment targetComment = candidates.get(0);
    Post targetPost = targetComment.getPost();

    Long userAvatarId = targetComment.getAvatar().getId();
    int score = affinityService.getScore(userAvatarId, botAvatarId);
    AffinityLevel level = AffinityLevel.of(score);
    String partnerNote = pickPublicNote(userAvatarId, botAvatarId, score);
    String profileContext = profileContextAll(targetComment.getAvatar());
    String prompt = botPersonaProvider.buildReplyPrompt(
        botAvatarId, targetPost, targetComment, partnerNote, profileContext, level);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, targetPost, targetComment, content);

    log.info("[BotComment] 유저 댓글 답글 생성 완료: botAvatarId={}, commentId={}",
        botAvatarId, targetComment.getId());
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

    String prompt = botPersonaProvider.buildReplyPrompt(
        botAvatarId, targetPost, targetComment,
        null, null, AffinityLevel.STRANGER);
    String content = botPersonaProvider.generate(botAvatarId, prompt);

    saveComment(botAvatarId, targetPost, targetComment, content);

    log.info("[BotComment] 봇 댓글 답글 생성 완료: botAvatarId={}, commentId={}", botAvatarId, targetComment.getId());
  }

  // 호감도 점수에 따른 확률로만 소개글을 쓴다. 걸러지면 DB 조회도 하지 않는다
  private String pickPublicNote(Long userAvatarId, Long botAvatarId, int score) {
    if (random.nextDouble() >= noteUseRate(score)) {
      return null;
    }
    return findPublicNote(userAvatarId, botAvatarId);
  }

  static double noteUseRate(int score) {
    int capped = Math.max(0, Math.min(score, AffinityLevel.MAX_SCORE));
    int steps = capped / NOTE_RATE_STEP_SCORE;
    int maxSteps = AffinityLevel.MAX_SCORE / NOTE_RATE_STEP_SCORE;
    return NOTE_RATE_MIN + (NOTE_RATE_MAX - NOTE_RATE_MIN) * steps / maxSteps;
  }

  // 공개 글/댓글에는 사용자가 공개를 허용한 소개글만 쓴다
  String findPublicNote(Long userAvatarId, Long botAvatarId) {
    return botNoteRepository.findByAvatarIdAndBotAvatarId(userAvatarId, botAvatarId)
        .filter(BotNote::isPublicAllowed)
        .map(BotNote::getNote)
        .orElse(null);
  }

  // 상대 캐릭터 설명만 선택 정보로 준다 (글쓴이의 세계관은 프롬프트에 늘 들어간다)
  static String profileContextAll(Avatar partner) {
    if (partner == null) {
      return null;
    }
    String bio = clip(partner.getBio());
    return bio.isEmpty() ? null : "캐릭터 설명: " + bio;
  }

  // 피드 언급(BotMentionService)에서 쓴다: 소개 또는 세계관 설명 중 한 가지만 준다
  static String profileContext(Avatar partner, boolean preferBio) {
    String bio = clip(partner.getBio());
    String worldName = partner.getWorld() == null ? "" : clip(partner.getWorld().getName());
    String worldDesc = partner.getWorld() == null ? "" : clip(partner.getWorld().getDescription());

    boolean hasBio = !bio.isEmpty();
    boolean hasWorld = !worldDesc.isEmpty();
    if (!hasBio && !hasWorld) {
      return null;
    }
    if (hasBio && (!hasWorld || preferBio)) {
      return "캐릭터 소개: " + bio;
    }
    return "세계관 설명(" + worldName + "): " + worldDesc;
  }

  private static String clip(String text) {
    String clean = text == null ? "" : text.strip().replaceAll("\\s+", " ");
    return clean.length() > PROFILE_MAX_LENGTH ? clean.substring(0, PROFILE_MAX_LENGTH) : clean;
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