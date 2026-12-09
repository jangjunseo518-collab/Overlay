package com.overlay.overlay.avatar.repository;

import com.overlay.overlay.avatar.entity.AffinityAction;
import com.overlay.overlay.avatar.entity.BotAffinityLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BotAffinityLogRepository extends JpaRepository<BotAffinityLog, Long> {

  boolean existsByAvatarIdAndBotAvatarIdAndActionAndTargetKey(
      Long avatarId, Long botAvatarId, AffinityAction action, long targetKey);
}