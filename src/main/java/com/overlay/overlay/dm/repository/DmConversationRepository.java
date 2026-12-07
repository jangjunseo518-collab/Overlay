package com.overlay.overlay.dm.repository;

import com.overlay.overlay.dm.entity.DmConversation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DmConversationRepository extends JpaRepository<DmConversation, Long> {

  Optional<DmConversation> findByAvatarLowIdAndAvatarHighId(Long lowId, Long highId);
}