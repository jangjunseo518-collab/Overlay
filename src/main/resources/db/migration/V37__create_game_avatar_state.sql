-- 아바타의 세계관별 상태 (레벨, 경험치, 현재 위치). 세계관마다 한 줄씩
CREATE TABLE game_avatar_world_states
(
    id               BIGSERIAL PRIMARY KEY,
    avatar_id        BIGINT    NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    zone_id          BIGINT    NOT NULL REFERENCES game_zones (id),
    level            INT       NOT NULL DEFAULT 1,
    exp              BIGINT    NOT NULL DEFAULT 0,
    current_place_id BIGINT REFERENCES game_places (id),
    created_at       TIMESTAMP NOT NULL,
    updated_at       TIMESTAMP NOT NULL,
    CONSTRAINT uq_game_avatar_world_states UNIQUE (avatar_id, zone_id),
    CONSTRAINT ck_game_avatar_world_states_level CHECK (level >= 1),
    CONSTRAINT ck_game_avatar_world_states_exp CHECK (exp >= 0)
);

-- AP 지갑. 아바타 한 명에 하나이고 모든 세계관이 같이 쓴다
CREATE TABLE game_ap_wallets
(
    id             BIGSERIAL PRIMARY KEY,
    avatar_id      BIGINT    NOT NULL UNIQUE REFERENCES characters (id) ON DELETE CASCADE,
    ap             INT       NOT NULL,
    last_grant_day DATE      NOT NULL,
    updated_at     TIMESTAMP NOT NULL,
    CONSTRAINT ck_game_ap_wallets_ap CHECK (ap >= 0)
);

-- AP 가 왜 늘고 줄었는지의 내역 (오류와 부정 사용을 추적하기 위한 기록)
CREATE TABLE game_ap_ledger
(
    id            BIGSERIAL PRIMARY KEY,
    avatar_id     BIGINT      NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    delta         INT         NOT NULL,
    balance_after INT         NOT NULL,
    reason        VARCHAR(40) NOT NULL,
    ref           VARCHAR(100),
    created_at    TIMESTAMP   NOT NULL
);
CREATE INDEX idx_game_ap_ledger_avatar ON game_ap_ledger (avatar_id, id);