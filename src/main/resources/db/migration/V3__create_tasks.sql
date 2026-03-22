CREATE TABLE task (
    id          BIGSERIAL    PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    status      VARCHAR(20)  NOT NULL DEFAULT 'TODO',
    priority    VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    project_id  BIGINT       NOT NULL REFERENCES project(id)   ON DELETE CASCADE,
    assignee_id BIGINT                REFERENCES jira_user(id) ON DELETE SET NULL,
    reporter_id BIGINT       NOT NULL REFERENCES jira_user(id) ON DELETE RESTRICT,
    parent_id   BIGINT                REFERENCES task(id)      ON DELETE CASCADE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_task_project    ON task(project_id);
CREATE INDEX idx_task_assignee   ON task(assignee_id);
CREATE INDEX idx_task_reporter   ON task(reporter_id);
CREATE INDEX idx_task_parent     ON task(parent_id);
CREATE INDEX idx_task_status     ON task(status);
-- Полнотекстовый поиск по заголовку и описанию
CREATE INDEX idx_task_fts ON task USING GIN (to_tsvector('russian', coalesce(title,'') || ' ' || coalesce(description,'')));
