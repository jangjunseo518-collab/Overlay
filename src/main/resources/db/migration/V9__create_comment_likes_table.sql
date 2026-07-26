CREATE TABLE comment_likes (
                               id             BIGSERIAL PRIMARY KEY,
                               comment_id     BIGINT       NOT NULL,
                               avatar_id      BIGINT       NOT NULL,
                               created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

                               CONSTRAINT uk_comment_likes_comment_avatar UNIQUE (comment_id, avatar_id),
                               CONSTRAINT fk_comment_likes_comment FOREIGN KEY (comment_id)
                                   REFERENCES comments(id) ON DELETE CASCADE,
                               CONSTRAINT fk_comment_likes_avatar FOREIGN KEY (avatar_id)
                                   REFERENCES characters(id) ON DELETE CASCADE
);

CREATE INDEX idx_comment_likes_comment ON comment_likes(comment_id);