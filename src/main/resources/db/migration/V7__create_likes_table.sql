CREATE TABLE likes (
                       id            BIGSERIAL PRIMARY KEY,
                       post_id       BIGINT       NOT NULL,
                       avatar_id     BIGINT       NOT NULL,
                       created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT uk_likes_post_avatar UNIQUE (post_id, avatar_id),
                       CONSTRAINT fk_likes_post FOREIGN KEY (post_id)
                           REFERENCES posts(id) ON DELETE CASCADE,
                       CONSTRAINT fk_likes_avatar FOREIGN KEY (avatar_id)
                           REFERENCES characters(id) ON DELETE CASCADE
);

CREATE INDEX idx_likes_post ON likes(post_id);