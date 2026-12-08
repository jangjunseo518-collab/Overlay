package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.BotNote;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BotNoteRepository extends JpaRepository<BotNote, Long> {

  Optional<BotNote> findByAvatarIdAndBotAvatarId(Long avatarId, Long botAvatarId);
}