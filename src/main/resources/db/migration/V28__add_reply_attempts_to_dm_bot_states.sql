-- 봇 답장 생성이 연속으로 실패한 횟수 (성공하면 0으로 되돌린다)
ALTER TABLE dm_bot_states
    ADD COLUMN reply_attempts INT NOT NULL DEFAULT 0;