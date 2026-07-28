package com.overlay.overlay.global.ai;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BotScheduleRepository extends JpaRepository<BotSchedule, Long> {

  boolean existsByScheduledDate(LocalDate date);

  List<BotSchedule> findByScheduledDateAndExecutedFalse(LocalDate date);
}