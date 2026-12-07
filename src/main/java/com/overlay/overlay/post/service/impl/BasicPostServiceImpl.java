package com.overlay.overlay.post.service.impl;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.ai.FirstPostGreetingReserver;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.global.file.FileStorageService;
import com.overlay.overlay.post.dto.PostUpdateRequest;
import com.overlay.overlay.post.dto.response.PostResponse;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.LikeRepository;
import com.overlay.overlay.post.repository.PostRepository;
import com.overlay.overlay.post.service.PostService;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicPostServiceImpl implements PostService {

  private final PostRepository postRepository;
  private final AvatarRepository avatarRepository;
  private final FileStorageService fileStorageService;
  private final WorldRepository worldRepository;
  private final UserRepository userRepository;
  private final LikeRepository likeRepository;
  private final FirstPostGreetingReserver firstPostGreetingReserver;

  @Override
  @Transactional
  public PostResponse createPost(Long userId, String content, MultipartFile image) {
    log.info("[Post] 생성 요청: userId={}", userId);

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Avatar avatar = user.getActiveAvatar();
    if (avatar == null) {
      throw new CustomException(ErrorCode.NO_ACTIVE_AVATAR);
    }

    if (content == null || content.isBlank()) {
      throw new CustomException(ErrorCode.INVALID_POST_CONTENT);
    }
    if (content.length() > 1000) {
      throw new CustomException(ErrorCode.POST_CONTENT_TOO_LONG);
    }

    String imageUrl = fileStorageService.store(image, "posts");

    Post post = Post.builder()
        .avatar(avatar)
        .content(content)
        .imageUrl(imageUrl)
        .build();

    Post saved = postRepository.save(post);

    // 이 캐릭터의 첫 글이면 봇 인사 예약
    if (postRepository.countByAvatar(avatar) == 1) {
      firstPostGreetingReserver.reserve();
    }

    log.info("[Post] 생성 완료: postId={}, userId={}", saved.getId(), userId);

    return PostResponse.from(saved, 0L, false);
  }

  @Override
  public Page<PostResponse> getGlobalFeed(Long userId, int page, int size) {
    Avatar myAvatar = resolveActiveAvatar(userId);

    PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    Page<Post> postPage = postRepository.findAll(pageable);

    return postPage.map(post -> toResponse(post, myAvatar));
  }

  @Override
  public List<PostResponse> getWorldFeed(Long worldId, Long userId) {
    World world = worldRepository.findById(worldId)
        .orElseThrow(() -> new CustomException(ErrorCode.WORLD_NOT_FOUND));

    List<Post> posts = postRepository.findByAvatarWorldOrderByCreatedAtDesc(world);
    Avatar myAvatar = resolveActiveAvatar(userId);

    return posts.stream()
        .map(post -> toResponse(post, myAvatar))
        .toList();
  }

  @Override
  public List<PostResponse> getPostsByAvatar(Long avatarId, Long userId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    List<Post> posts = postRepository.findByAvatarOrderByCreatedAtDesc(avatar);
    Avatar myAvatar = resolveActiveAvatar(userId);

    return posts.stream()
        .map(post -> toResponse(post, myAvatar))
        .toList();
  }

  @Override
  @Transactional
  public PostResponse updatePost(Long userId, Long postId, PostUpdateRequest request) {
    log.info("[Post] 수정 요청: userId={}, postId={}", userId, postId);

    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (!post.getAvatar().getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.POST_FORBIDDEN);
    }

    post.update(request.content());

    Avatar myAvatar = resolveActiveAvatar(userId);
    PostResponse postResponse = toResponse(post, myAvatar);

    log.info("[Post] 수정 완료: postId={}", postId);

    return postResponse;
  }

  @Override
  @Transactional
  public void deletePost(Long userId, Long postId) {
    log.info("[Post] 삭제 요청: userId={}, postId={}", userId, postId);

    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
    if (!post.getAvatar().getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.POST_FORBIDDEN);
    }
    postRepository.delete(post);

    log.info("[Post] 삭제 완료: postId={}, userId={}", postId, userId);
  }

  private Avatar resolveActiveAvatar(Long userId) {
    if (userId == null) {
      return null;
    }
    return userRepository.findById(userId)
        .map(User::getActiveAvatar)
        .orElse(null);
  }

  private PostResponse toResponse(Post post, Avatar myAvatar) {
    long likeCount = likeRepository.countByPost(post);
    boolean liked = myAvatar != null
        && likeRepository.findByPostAndAvatar(post, myAvatar).isPresent();
    return PostResponse.from(post, likeCount, liked);
  }
}