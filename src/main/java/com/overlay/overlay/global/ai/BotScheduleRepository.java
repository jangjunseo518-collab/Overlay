package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BotScheduleRepository extends JpaRepository<BotSchedule, Long> {

  @Modifying
  @Query("UPDATE BotSchedule b SET b.executed = true WHERE b.id = :id AND b.executed = false")
  int claimSchedule(@Param("id") Long id);

  boolean existsByScheduledDate(LocalDate date);

  List<BotSchedule> findByScheduledDateAndExecutedFalse(LocalDate date);

  // 특정 종류(type)의 스케줄만 조회
  List<BotSchedule> findByScheduledDateAndExecutedFalseAndTypeIn(
      LocalDate date, List<BotScheduleType> types
  );

  boolean existsByScheduledDateAndType(LocalDate date, BotScheduleType type);
}