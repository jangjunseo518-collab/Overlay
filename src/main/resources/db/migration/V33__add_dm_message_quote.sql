ALTER TABLE dm_messages
    ADD COLUMN quote_author_name  VARCHAR(100),
    ADD COLUMN quote_content      VARCHAR(500),
    ADD COLUMN quote_post_content VARCHAR(1000);