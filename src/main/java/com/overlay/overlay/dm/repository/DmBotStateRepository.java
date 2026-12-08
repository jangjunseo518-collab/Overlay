package com.overlay.overlay.dm.repository;

import com.overlay.overlay.dm.entity.DmBotState;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DmBotStateRepository extends JpaRepository<DmBotState, Long> {

  // 답장 시각이 된 방을 오래된 순으로 (B-3에서 잠금 조회로 바꿀 예정)
  List<DmBotState> findByReplyDueAtLessThanEqualOrderByReplyDueAtAsc(
      LocalDateTime now, Pageable pageable);
}