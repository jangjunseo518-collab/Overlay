-- 사용자 캐릭터가 봇에게 직접 남기는 "나에 대한 소개"
CREATE TABLE bot_notes
(
    id             BIGSERIAL PRIMARY KEY,
    avatar_id      BIGINT       NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    bot_avatar_id  BIGINT       NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    note           VARCHAR(200) NOT NULL,
    public_allowed BOOLEAN      NOT NULL DEFAULT FALSE,
    updated_at     TIMESTAMP    NOT NULL,
    CONSTRAINT uq_bot_notes_avatar_bot UNIQUE (avatar_id, bot_avatar_id)
);