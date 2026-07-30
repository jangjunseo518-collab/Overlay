SELECT COUNT(*) FROM bot_schedules
WHERE scheduled_date = CURRENT_DATE
  AND executed = false;