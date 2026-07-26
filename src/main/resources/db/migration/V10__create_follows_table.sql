CREATE TABLE follows (
                         id              BIGSERIAL PRIMARY KEY,
                         follower_id     BIGINT       NOT NULL,
                         following_id    BIGINT       NOT NULL,
                         created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

                         CONSTRAINT uk_follows_follower_following UNIQUE (follower_id, following_id),
                         CONSTRAINT fk_follows_follower FOREIGN KEY (follower_id)
                             REFERENCES characters(id) ON DELETE CASCADE,
                         CONSTRAINT fk_follows_following FOREIGN KEY (following_id)
                             REFERENCES characters(id) ON DELETE CASCADE
);

CREATE INDEX idx_follows_follower ON follows(follower_id);
CREATE INDEX idx_follows_following ON follows(following_id);