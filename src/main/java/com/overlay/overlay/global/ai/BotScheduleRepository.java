package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BotScheduleRepository extends JpaRepository<BotSchedule, Long> {

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("UPDATE BotSchedule b SET b.executed = true " +
      "WHERE b.id = :id AND b.executed = false AND b.type = :type")
  int claimSchedule(@Param("id") Long id, @Param("type") BotScheduleType type);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("UPDATE BotSchedule b SET b.executed = false, b.waiting = true " +
      "WHERE b.id = :id AND b.executed = true")
  int markWaiting(@Param("id") Long id);

  List<BotSchedule> findByScheduledDateAndExecutedFalseAndTypeIn(
      LocalDate date, List<BotScheduleType> types
  );

  boolean existsByScheduledDateAndType(LocalDate date, BotScheduleType type);
}