CREATE TABLE bot_affinities (
                                id BIGSERIAL PRIMARY KEY,
                                avatar_id BIGINT NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
                                bot_avatar_id BIGINT NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
                                score INT NOT NULL DEFAULT 0,
                                today_gained INT NOT NULL DEFAULT 0,
                                gained_date DATE NOT NULL,
                                updated_at TIMESTAMP NOT NULL,
                                CONSTRAINT uq_bot_affinities_avatar_bot UNIQUE (avatar_id, bot_avatar_id)
);

CREATE TABLE bot_affinity_logs (
                                   id BIGSERIAL PRIMARY KEY,
                                   avatar_id BIGINT NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
                                   bot_avatar_id BIGINT NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
                                   action VARCHAR(20) NOT NULL,
                                   target_key BIGINT NOT NULL,
                                   points INT NOT NULL,
                                   created_at TIMESTAMP NOT NULL,
                                   CONSTRAINT uq_bot_affinity_logs UNIQUE (avatar_id, bot_avatar_id, action, target_key)
);