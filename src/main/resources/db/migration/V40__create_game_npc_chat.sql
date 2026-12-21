-- NPC 와의 대화 횟수. 아바타, NPC, 시간 구간마다 한 줄이고 used 가 이번 구간에 쓴 횟수다
CREATE TABLE game_npc_chat_counters
(
    id           BIGSERIAL PRIMARY KEY,
    avatar_id    BIGINT    NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    npc_id       BIGINT    NOT NULL REFERENCES game_npcs (id),
    window_index BIGINT    NOT NULL,
    used         INT       NOT NULL DEFAULT 0,
    updated_at   TIMESTAMP NOT NULL,
    CONSTRAINT uq_game_npc_chat_counters UNIQUE (avatar_id, npc_id, window_index),
    CONSTRAINT ck_game_npc_chat_counters_used CHECK (used >= 0)
);

-- 아바타와 NPC 가 주고받은 대화 기록
CREATE TABLE game_npc_chat_messages
(
    id         BIGSERIAL PRIMARY KEY,
    avatar_id  BIGINT        NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    npc_id     BIGINT        NOT NULL REFERENCES game_npcs (id),
    role       VARCHAR(10)   NOT NULL,
    text       VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP     NOT NULL,
    CONSTRAINT ck_game_npc_chat_messages_role CHECK (role IN ('USER', 'NPC'))
);
CREATE INDEX idx_game_npc_chat_messages_pair ON game_npc_chat_messages (avatar_id, npc_id, id);