CREATE TABLE reports (
                         id                  BIGSERIAL PRIMARY KEY,
                         reporter_user_id    BIGINT        NOT NULL,
                         target_type         VARCHAR(20)   NOT NULL,
                         target_id           BIGINT        NOT NULL,
                         reason              VARCHAR(500)  NOT NULL,
                         status              VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
                         created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                         CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_user_id)
                             REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_reports_target ON reports(target_type, target_id);
CREATE INDEX idx_reports_status ON reports(status);