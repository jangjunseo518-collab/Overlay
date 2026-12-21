-- 게임(세계관 체험하기) 콘텐츠 정의 테이블
-- 원본은 resources/content/<zone>/*.yaml 이고, 로더가 code 기준으로 반영한다.
-- 사라진 항목은 삭제하지 않고 active=false 로 둔다.

CREATE TABLE game_zones
(
    id         BIGSERIAL PRIMARY KEY,
    code       VARCHAR(40)  NOT NULL UNIQUE,
    name       VARCHAR(100) NOT NULL,
    -- 기존 worlds 와의 연결. 운영 DB를 확인해 나중에 채운다
    world_id   BIGINT REFERENCES worlds (id) ON DELETE SET NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP    NOT NULL
);

CREATE TABLE game_codex_categories
(
    id         BIGSERIAL PRIMARY KEY,
    code       VARCHAR(60)  NOT NULL UNIQUE,
    zone_id    BIGINT       NOT NULL REFERENCES game_zones (id),
    name       VARCHAR(100) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP    NOT NULL
);
CREATE INDEX idx_game_codex_categories_zone ON game_codex_categories (zone_id);

-- 미궁, 숲, 던전 같은 구역. 안의 단계(stage)는 game_places 에 순서(stage_order)로 들어간다
CREATE TABLE game_areas
(
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(60)  NOT NULL UNIQUE,
    zone_id       BIGINT       NOT NULL REFERENCES game_zones (id),
    name          VARCHAR(100) NOT NULL,
    -- 이웃한 단계로 오갈 때 드는 AP
    stage_move_ap INT          NOT NULL DEFAULT 1,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at    TIMESTAMP    NOT NULL
);
CREATE INDEX idx_game_areas_zone ON game_areas (zone_id);

CREATE TABLE game_places
(
    id                   BIGSERIAL PRIMARY KEY,
    code                 VARCHAR(60)   NOT NULL UNIQUE,
    zone_id              BIGINT        NOT NULL REFERENCES game_zones (id),
    area_id              BIGINT REFERENCES game_areas (id),
    stage_order          INT,
    kind                 VARCHAR(20)   NOT NULL,
    name                 VARCHAR(100)  NOT NULL,
    description          VARCHAR(2000) NOT NULL,
    min_level            INT           NOT NULL DEFAULT 1,
    -- true 면 단계 순서 이동에서 제외된다 (히든 스테이지)
    hidden               BOOLEAN       NOT NULL DEFAULT FALSE,
    image_key            VARCHAR(100),
    codex_category_id    BIGINT REFERENCES game_codex_categories (id),
    codex_order          INT,
    active               BOOLEAN       NOT NULL DEFAULT TRUE,
    updated_at           TIMESTAMP     NOT NULL,
    -- stage_order 의 중복은 DB가 아니라 로더 검증에서 막는다 (순서를 바꿀 때 일시 충돌 방지)
    CONSTRAINT ck_game_places_area_stage CHECK ((area_id IS NULL) = (stage_order IS NULL))
);
CREATE INDEX idx_game_places_zone ON game_places (zone_id);
CREATE INDEX idx_game_places_area ON game_places (area_id);

-- 구역 단계 이동 외에 직접 연결하는 이동 경로 (마을 안 이동, 구역 입구 등)
CREATE TABLE game_place_links
(
    id            BIGSERIAL PRIMARY KEY,
    from_place_id BIGINT NOT NULL REFERENCES game_places (id),
    to_place_id   BIGINT NOT NULL REFERENCES game_places (id),
    ap_cost       INT    NOT NULL DEFAULT 1,
    CONSTRAINT uq_game_place_links UNIQUE (from_place_id, to_place_id)
);

CREATE TABLE game_npcs
(
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(60)   NOT NULL UNIQUE,
    zone_id       BIGINT        NOT NULL REFERENCES game_zones (id),
    name          VARCHAR(100)  NOT NULL,
    -- 봇 캐릭터와 연결된 NPC면 해당 아바타 id
    avatar_id     BIGINT REFERENCES characters (id) ON DELETE SET NULL,
    home_place_id BIGINT        NOT NULL REFERENCES game_places (id),
    mobility      VARCHAR(20)   NOT NULL,
    description   VARCHAR(1000) NOT NULL,
    -- 대화 3회가 끝났을 때 고정으로 보여주는 마무리 대사 (AI 호출 없음)
    farewell_line VARCHAR(300)  NOT NULL,
    image_key     VARCHAR(100),
    active        BOOLEAN       NOT NULL DEFAULT TRUE,
    updated_at    TIMESTAMP     NOT NULL
);
CREATE INDEX idx_game_npcs_zone ON game_npcs (zone_id);

-- 돌아다니는 NPC 가 있을 수 있는 장소와 가중치
CREATE TABLE game_npc_spots
(
    id       BIGSERIAL PRIMARY KEY,
    npc_id   BIGINT NOT NULL REFERENCES game_npcs (id),
    place_id BIGINT NOT NULL REFERENCES game_places (id),
    weight   INT    NOT NULL DEFAULT 1,
    CONSTRAINT uq_game_npc_spots UNIQUE (npc_id, place_id),
    CONSTRAINT ck_game_npc_spots_weight CHECK (weight > 0)
);

-- 아이템, 몬스터, 마법생물, 작물, 물고기, 도구 등. 종류는 kind 로 구분한다
CREATE TABLE game_entries
(
    id                BIGSERIAL PRIMARY KEY,
    code              VARCHAR(60)   NOT NULL UNIQUE,
    zone_id           BIGINT        NOT NULL REFERENCES game_zones (id),
    kind              VARCHAR(30)   NOT NULL,
    name              VARCHAR(100)  NOT NULL,
    description       VARCHAR(2000) NOT NULL,
    rarity            VARCHAR(20),
    image_key         VARCHAR(100),
    codex_category_id BIGINT REFERENCES game_codex_categories (id),
    codex_order       INT,
    -- 종류별 능력치 등 세계관마다 다른 값 (JSON 문자열)
    attributes        VARCHAR(4000) NOT NULL DEFAULT '{}',
    active            BOOLEAN       NOT NULL DEFAULT TRUE,
    updated_at        TIMESTAMP     NOT NULL
);
CREATE INDEX idx_game_entries_zone ON game_entries (zone_id);