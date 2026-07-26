CREATE TABLE comments (
                          id                   BIGSERIAL PRIMARY KEY,
                          post_id              BIGINT        NOT NULL,
                          avatar_id            BIGINT        NOT NULL,
                          parent_comment_id    BIGINT,
                          content              VARCHAR(500)  NOT NULL,
                          created_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                          CONSTRAINT fk_comments_post FOREIGN KEY (post_id)
                              REFERENCES posts(id) ON DELETE CASCADE,
                          CONSTRAINT fk_comments_avatar FOREIGN KEY (avatar_id)
                              REFERENCES characters(id) ON DELETE CASCADE,
                          CONSTRAINT fk_comments_parent FOREIGN KEY (parent_comment_id)
                              REFERENCES comments(id) ON DELETE CASCADE
);

CREATE INDEX idx_comments_post ON comments(post_id);
CREATE INDEX idx_comments_parent ON comments(parent_comment_id);