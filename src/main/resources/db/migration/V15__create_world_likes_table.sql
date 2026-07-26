CREATE TABLE world_likes (
                             id            BIGSERIAL PRIMARY KEY,
                             world_id      BIGINT       NOT NULL,
                             avatar_id     BIGINT       NOT NULL,
                             created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

                             CONSTRAINT uk_world_likes_world_avatar UNIQUE (world_id, avatar_id),
                             CONSTRAINT fk_world_likes_world FOREIGN KEY (world_id)
                                 REFERENCES worlds(id) ON DELETE CASCADE,
                             CONSTRAINT fk_world_likes_avatar FOREIGN KEY (avatar_id)
                                 REFERENCES characters(id) ON DELETE CASCADE
);

CREATE INDEX idx_world_likes_world ON world_likes(world_id);