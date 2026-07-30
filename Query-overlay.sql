SELECT * FROM bot_schedules WHERE scheduled_date = '2026-07-29' ORDER BY scheduled_time;

SELECT * FROM bot_schedules WHERE scheduled_date = '2026-07-28' ORDER BY scheduled_time;

SELECT * FROM bot_schedules ORDER BY id DESC LIMIT 20;

SELECT * FROM bot_schedules ORDER BY id DESC LIMIT 5;


SELECT id, bot_avatar_id, type, scheduled_time, executed
FROM bot_schedules
WHERE scheduled_date = CURRENT_DATE
  AND type IN ('USER_COMMENT', 'BOT_COMMENT', 'REPLY_TO_USER', 'REPLY_TO_BOT')
  AND executed = false
ORDER BY bot_avatar_id, type;


WITH ordered AS (
    SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS rn
    FROM bot_schedules
    WHERE scheduled_date = CURRENT_DATE
      AND type IN ('USER_COMMENT', 'BOT_COMMENT', 'REPLY_TO_USER', 'REPLY_TO_BOT')
      AND executed = false
)
UPDATE bot_schedules b
SET scheduled_time = NOW() + (ordered.rn * INTERVAL '1 minute')
FROM ordered
WHERE b.id = ordered.id;


SELECT id, bot_avatar_id, type, scheduled_time, executed
FROM bot_schedules
WHERE scheduled_date = CURRENT_DATE
  AND type = 'POST'
ORDER BY scheduled_time;

SELECT * FROM bot_schedules WHERE id = 17;

DELETE FROM posts WHERE character_id IN (1000,1001,1002,1003,1004,1005,1006,1007);