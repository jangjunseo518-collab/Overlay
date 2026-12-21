-- 날씨 프로필과 규칙. 원본은 content yaml 의 weather_profiles 이다
CREATE TABLE game_weather_profiles
(
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(60)  NOT NULL UNIQUE,
    zone_id      BIGINT       NOT NULL REFERENCES game_zones (id),
    name         VARCHAR(100) NOT NULL,
    -- 계절을 다르게 보이게 하는 규칙. 예: WINTER:SUMMER (여러 개면 쉼표로 잇는다)
    season_remap VARCHAR(100) NOT NULL DEFAULT '',
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at   TIMESTAMP    NOT NULL
);
CREATE INDEX idx_game_weather_profiles_zone ON game_weather_profiles (zone_id);

CREATE TABLE game_weather_rules
(
    id         BIGSERIAL PRIMARY KEY,
    profile_id BIGINT      NOT NULL REFERENCES game_weather_profiles (id),
    season     VARCHAR(20) NOT NULL,
    weather    VARCHAR(20) NOT NULL,
    weight     INT         NOT NULL,
    CONSTRAINT uq_game_weather_rules UNIQUE (profile_id, season, weather),
    CONSTRAINT ck_game_weather_rules_weight CHECK (weight > 0)
);

-- 장소의 날씨 프로필. 비어 있으면 실내(날씨 없음)
ALTER TABLE game_places
    ADD COLUMN weather_profile_id BIGINT REFERENCES game_weather_profiles (id);