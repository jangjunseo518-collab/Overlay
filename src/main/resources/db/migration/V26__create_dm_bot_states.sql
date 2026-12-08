-- 봇과의 DM 방마다 답장 예약과 답장 횟수 구간(window)을 저장한다
CREATE TABLE dm_bot_states (
                               conversation_id     BIGINT    PRIMARY KEY,
                               bot_avatar_id       BIGINT    NOT NULL,
                               reply_due_at        TIMESTAMP,
                               window_started_at   TIMESTAMP,
                               window_reply_count  INT       NOT NULL DEFAULT 0,
                               window_limit        INT       NOT NULL DEFAULT 0,
                               updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                               CONSTRAINT fk_dm_bot_state_conv FOREIGN KEY (conversation_id)
                                   REFERENCES dm_conversations(id) ON DELETE CASCADE,
                               CONSTRAINT fk_dm_bot_state_bot FOREIGN KEY (bot_avatar_id)
                                   REFERENCES characters(id) ON DELETE CASCADE
);

-- 답장 시각이 된 방을 빠르게 찾기 위한 인덱스 (대기 중인 방만 포함)
CREATE INDEX idx_dm_bot_state_due ON dm_bot_states(reply_due_at)
    WHERE reply_due_at IS NOT NULL;