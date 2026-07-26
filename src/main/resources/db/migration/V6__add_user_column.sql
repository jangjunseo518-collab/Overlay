ALTER TABLE users
    ADD COLUMN active_avatar_id BIGINT,
    ADD CONSTRAINT fk_users_active_avatar FOREIGN KEY (active_avatar_id)
        REFERENCES characters(id) ON DELETE SET NULL;