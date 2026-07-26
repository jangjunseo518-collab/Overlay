-- ============================
-- USER
-- ============================
CREATE TABLE users (
                       id            BIGSERIAL PRIMARY KEY,
                       email         VARCHAR(100)  NOT NULL,
                       password      VARCHAR(255)  NOT NULL,
                       nickname      VARCHAR(30)   NOT NULL,
                       created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT uk_users_email UNIQUE (email),
                       CONSTRAINT uk_users_nickname UNIQUE (nickname)
);

-- ============================
-- WORLD (세계관)
-- ============================
CREATE TABLE worlds (
                        id            BIGSERIAL PRIMARY KEY,
                        name          VARCHAR(50)   NOT NULL,
                        description   VARCHAR(300),
                        genre         VARCHAR(30),
                        creator_id    BIGINT        NOT NULL,
                        created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                        CONSTRAINT fk_worlds_creator FOREIGN KEY (creator_id)
                            REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_worlds_creator ON worlds(creator_id);

-- ============================
-- CHARACTER (아바타/캐릭터)
-- ============================
CREATE TABLE characters (
                            id                  BIGSERIAL PRIMARY KEY,
                            user_id             BIGINT        NOT NULL,
                            world_id            BIGINT        NOT NULL,
                            name                VARCHAR(30)   NOT NULL,
                            bio                 VARCHAR(300),
                            profile_image_url   VARCHAR(500),
                            created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                            CONSTRAINT fk_characters_user FOREIGN KEY (user_id)
                                REFERENCES users(id) ON DELETE CASCADE,
                            CONSTRAINT fk_characters_world FOREIGN KEY (world_id)
                                REFERENCES worlds(id) ON DELETE RESTRICT
);

CREATE INDEX idx_characters_user ON characters(user_id);
CREATE INDEX idx_characters_world ON characters(world_id);

-- ============================
-- POST (타임라인 포스트)
-- ============================
CREATE TABLE posts (
                       id            BIGSERIAL PRIMARY KEY,
                       character_id  BIGINT        NOT NULL,
                       content       VARCHAR(1000) NOT NULL,
                       image_url     VARCHAR(500),
                       created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT fk_posts_character FOREIGN KEY (character_id)
                           REFERENCES characters(id) ON DELETE CASCADE
);

CREATE INDEX idx_posts_character ON posts(character_id);
CREATE INDEX idx_posts_created_at ON posts(created_at);