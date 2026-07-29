package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BotScheduleRepository extends JpaRepository<BotSchedule, Long> {

  boolean existsByScheduledDate(LocalDate date);

  List<BotSchedule> findByScheduledDateAndExecutedFalse(LocalDate date);

  // 특정 종류(type)의 스케줄만 조회
  List<BotSchedule> findByScheduledDateAndExecutedFalseAndTypeIn(
      LocalDate date, List<BotScheduleType> types
  );

  boolean existsByScheduledDateAndType(LocalDate date, BotScheduleType type);
}