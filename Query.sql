-- 자식 테이블부터 지워야 함 (FK 순서 역순)
DELETE FROM posts;
DELETE FROM characters;
DELETE FROM worlds;
DELETE FROM users;

TRUNCATE TABLE posts, characters, worlds, users RESTART IDENTITY CASCADE;

DELETE FROM flyway_schema_history WHERE version IN ('5', '6');
ALTER TABLE worlds DROP COLUMN IF EXISTS population;

DELETE FROM flyway_schema_history WHERE version = '11';
DROP TABLE IF EXISTS reports;

DROP DATABASE overlay_sns;
CREATE DATABASE overlay_sns;