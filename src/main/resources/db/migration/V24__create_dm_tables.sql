CREATE TABLE dm_conversations (
                                  id                     BIGSERIAL PRIMARY KEY,
                                  avatar_low_id          BIGINT,
                                  avatar_high_id         BIGINT,
                                  low_left               BOOLEAN   NOT NULL DEFAULT FALSE,
                                  high_left              BOOLEAN   NOT NULL DEFAULT FALSE,
                                  low_visible_from_id    BIGINT    NOT NULL DEFAULT 0,
                                  high_visible_from_id   BIGINT    NOT NULL DEFAULT 0,
                                  low_last_read_id       BIGINT    NOT NULL DEFAULT 0,
                                  high_last_read_id      BIGINT    NOT NULL DEFAULT 0,
                                  last_message_at        TIMESTAMP,
                                  created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  CONSTRAINT fk_dm_conv_low  FOREIGN KEY (avatar_low_id)
                                      REFERENCES characters(id) ON DELETE SET NULL,
                                  CONSTRAINT fk_dm_conv_high FOREIGN KEY (avatar_high_id)
                                      REFERENCES characters(id) ON DELETE SET NULL,
                                  CONSTRAINT uq_dm_conv_pair UNIQUE (avatar_low_id, avatar_high_id),
                                  CONSTRAINT ck_dm_conv_order CHECK (avatar_low_id < avatar_high_id)
);

CREATE INDEX idx_dm_conv_low  ON dm_conversations(avatar_low_id, last_message_at DESC);
CREATE INDEX idx_dm_conv_high ON dm_conversations(avatar_high_id, last_message_at DESC);

CREATE TABLE dm_messages (
                             id                BIGSERIAL PRIMARY KEY,
                             conversation_id   BIGINT        NOT NULL,
                             sender_avatar_id  BIGINT,
                             content           VARCHAR(1000) NOT NULL,
                             created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                             CONSTRAINT fk_dm_msg_conv   FOREIGN KEY (conversation_id)
                                 REFERENCES dm_conversations(id) ON DELETE CASCADE,
                             CONSTRAINT fk_dm_msg_sender FOREIGN KEY (sender_avatar_id)
                                 REFERENCES characters(id) ON DELETE SET NULL
);

CREATE INDEX idx_dm_msg_conv ON dm_messages(conversation_id, id);