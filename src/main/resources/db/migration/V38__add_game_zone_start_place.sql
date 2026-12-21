-- 세계관에 처음 들어온 아바타가 서는 장소
ALTER TABLE game_zones
    ADD COLUMN start_place_id BIGINT REFERENCES game_places (id) ON DELETE SET NULL;