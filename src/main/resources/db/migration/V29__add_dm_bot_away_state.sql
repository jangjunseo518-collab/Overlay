-- 봇이 자리를 비운 상태: away_until까지 사용자 입력을 잠그고, 이유(COOLDOWN/ERROR/LIMIT)를 함께 기록한다
ALTER TABLE dm_bot_states
    ADD COLUMN away_until  TIMESTAMP,
    ADD COLUMN away_reason VARCHAR(20);