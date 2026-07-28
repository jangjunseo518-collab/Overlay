CREATE TABLE bot_schedules (
                               id BIGSERIAL PRIMARY KEY,
                               bot_avatar_id BIGINT NOT NULL,
                               scheduled_date DATE NOT NULL,
                               scheduled_time TIMESTAMP NOT NULL,
                               executed BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_bot_schedules_date ON bot_schedules(scheduled_date);
CREATE INDEX idx_bot_schedules_executed ON bot_schedules(executed);