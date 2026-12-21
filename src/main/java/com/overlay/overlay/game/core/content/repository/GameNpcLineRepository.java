package com.overlay.overlay.game.core.content.repository;

import com.overlay.overlay.game.core.content.entity.GameNpcLine;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameNpcLineRepository extends JpaRepository<GameNpcLine, Long> {

  // id 순서 = yaml 에 적은 순서
  List<GameNpcLine> findByNpcIdInOrderByIdAsc(Collection<Long> npcIds);
}