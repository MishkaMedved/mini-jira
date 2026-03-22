CREATE TABLE project (
    id          BIGSERIAL     PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    description TEXT,
    owner_id    BIGINT        NOT NULL REFERENCES jira_user(id) ON DELETE RESTRICT,
    created_at  TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_project_owner ON project(owner_id);
