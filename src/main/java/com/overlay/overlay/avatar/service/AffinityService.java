package com.overlay.overlay.avatar.service;

import com.overlay.overlay.avatar.dto.response.AffinityStatusResponse;
import com.overlay.overlay.avatar.entity.AffinityLevel;

public interface AffinityService {

  // 봇에게 보낸 DM (그날 첫 DM만 점수)
  void recordDm(Long avatarId, Long botAvatarId);

  // 봇 글에 누른 좋아요 (글당 한 번)
  void recordLike(Long avatarId, Long botAvatarId, Long postId);

  // 봇 글에 단 댓글 (글당 한 번)
  void recordComment(Long avatarId, Long botAvatarId, Long postId);

  // 봇 댓글에 단 답글 (글당 한 번)
  void recordReply(Long avatarId, Long botAvatarId, Long postId);

  int getScore(Long avatarId, Long botAvatarId);

  AffinityLevel getLevel(Long avatarId, Long botAvatarId);

  // 내 캐릭터(avatarId)와 봇의 호감도 상태 (본인 캐릭터만 조회 가능)
  AffinityStatusResponse getStatus(Long userId, Long avatarId, Long botAvatarId);

  // 봇에게 소개글을 처음 남김 (캐릭터당 한 번, 하루 한도와 별개)
  void recordNote(Long avatarId, Long botAvatarId);

  // 봇을 팔로우함 (캐릭터당 한 번, 하루 한도와 별개)
  void recordFollow(Long avatarId, Long botAvatarId);

}