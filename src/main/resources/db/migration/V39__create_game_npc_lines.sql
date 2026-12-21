-- NPC 가 하는 말. 인사말(GREETING)과 바쁘다고 둘러대는 말(BUSY)을 yaml 순서대로 저장한다
CREATE TABLE game_npc_lines
(
    id     BIGSERIAL PRIMARY KEY,
    npc_id BIGINT       NOT NULL REFERENCES game_npcs (id),
    kind   VARCHAR(20)  NOT NULL,
    text   VARCHAR(300) NOT NULL,
    CONSTRAINT ck_game_npc_lines_kind CHECK (kind IN ('GREETING', 'BUSY'))
);

CREATE INDEX idx_game_npc_lines_npc ON game_npc_lines (npc_id);