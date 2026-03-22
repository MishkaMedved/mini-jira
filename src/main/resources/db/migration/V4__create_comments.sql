CREATE TABLE comment (
    id         BIGSERIAL  PRIMARY KEY,
    text       TEXT       NOT NULL,
    author_id  BIGINT     NOT NULL REFERENCES jira_user(id) ON DELETE RESTRICT,
    task_id    BIGINT     NOT NULL REFERENCES task(id)      ON DELETE CASCADE,
    created_at TIMESTAMP  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_comment_task   ON comment(task_id);
CREATE INDEX idx_comment_author ON comment(author_id);
