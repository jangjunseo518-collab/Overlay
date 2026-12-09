package com.overlay.overlay.avatar.service.impl;

import com.overlay.overlay.avatar.dto.response.BotNoteResponse;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.entity.BotNote;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.avatar.repository.BotNoteRepository;
import com.overlay.overlay.avatar.service.AffinityService;
import com.overlay.overlay.avatar.service.BotNoteService;
import com.overlay.overlay.global.ai.BotPersonaProvider;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 사용자 캐릭터가 봇에게 남기는 "나에 대한 소개"를 관리한다 (본인만 읽고 쓸 수 있다)
@Service
@RequiredArgsConstructor
public class BasicBotNoteServiceImpl implements BotNoteService {

  private final BotNoteRepository noteRepository;
  private final AvatarRepository avatarRepository;
  private final BotPersonaProvider botPersonaProvider;
  private final AffinityService affinityService;

  @Override
  @Transactional(readOnly = true)
  public BotNoteResponse get(Long userId, Long avatarId, Long botAvatarId) {
    requireOwnedAvatar(userId, avatarId);
    requireBot(botAvatarId);
    return noteRepository.findByAvatarIdAndBotAvatarId(avatarId, botAvatarId)
        .map(BotNoteResponse::from)
        .orElseGet(() -> BotNoteResponse.empty(botAvatarId));
  }

  @Override
  @Transactional
  public BotNoteResponse save(Long userId, Long avatarId, Long botAvatarId,
      String note, boolean publicAllowed) {
    requireOwnedAvatar(userId, avatarId);
    requireBot(botAvatarId);
    String normalized = normalize(note);

    BotNote saved = noteRepository.findByAvatarIdAndBotAvatarId(avatarId, botAvatarId)
        .map(existing -> {
          existing.update(normalized, publicAllowed);
          return existing;
        })
        .orElseGet(() -> noteRepository.save(
            BotNote.create(avatarId, botAvatarId, normalized, publicAllowed)));

    affinityService.recordNote(avatarId, botAvatarId);

    return BotNoteResponse.from(saved);

  }

  @Override
  @Transactional
  public void delete(Long userId, Long avatarId, Long botAvatarId) {
    requireOwnedAvatar(userId, avatarId);
    requireBot(botAvatarId);
    noteRepository.findByAvatarIdAndBotAvatarId(avatarId, botAvatarId)
        .ifPresent(noteRepository::delete);
  }

  // 프롬프트 형식을 깨지 않도록 줄바꿈과 연속 공백을 한 칸으로 정리한다
  private static String normalize(String note) {
    return note.strip().replaceAll("\\s+", " ");
  }

  private void requireOwnedAvatar(Long userId, Long avatarId) {
    Avatar avatar = avatarRepository.findById(avatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));
    if (!avatar.getUser().getId().equals(userId)) {
      throw new CustomException(ErrorCode.AVATAR_FORBIDDEN);
    }
  }

  private void requireBot(Long botAvatarId) {
    if (!botPersonaProvider.isBot(botAvatarId)) {
      throw new CustomException(ErrorCode.BOT_NOTE_INVALID_TARGET);
    }
  }
}