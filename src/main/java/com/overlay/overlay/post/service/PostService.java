package com.overlay.overlay.post.service;

import com.overlay.overlay.post.dto.PostUpdateRequest;
import com.overlay.overlay.post.dto.response.PostResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

public interface PostService {

  PostResponse createPost(Long userId, String content, MultipartFile image);

  Page<PostResponse> getGlobalFeed(Long userId, int page, int size);
  List<PostResponse> getWorldFeed(Long worldId, Long userId);

  List<PostResponse> getPostsByAvatar(Long avatarId, Long userId);

  PostResponse updatePost(Long userId, Long postId, PostUpdateRequest request);

  void deletePost(Long userId, Long postId);
}