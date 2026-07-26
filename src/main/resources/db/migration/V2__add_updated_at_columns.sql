-- users 테이블에 updated_at 추가
ALTER TABLE users
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- worlds 테이블에 updated_at 추가 (PATCH /api/worlds/{worldId} 존재)
ALTER TABLE worlds
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- characters 테이블에 updated_at 추가 (PATCH /api/characters/{characterId} 존재)
ALTER TABLE characters
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- posts 테이블에 updated_at 추가 (PATCH /api/posts/{postId} 신규 추가)
ALTER TABLE posts
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;