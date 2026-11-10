CREATE TABLE feed_backfill_job (
    id               uuid        PRIMARY KEY,
    friendship_id    uuid,
    user_a_id        uuid        NOT NULL,
    user_b_id        uuid        NOT NULL,
    trigger_event_id uuid        NOT NULL UNIQUE,
    workflow_key     bigint      UNIQUE,
    status           varchar(20) NOT NULL DEFAULT 'PENDING',
    started_at       timestamptz,
    completed_at     timestamptz,
    created_at       timestamptz NOT NULL DEFAULT now(),
    error_message    text
);
CREATE INDEX feed_backfill_job_friendship_idx ON feed_backfill_job (friendship_id);
CREATE INDEX feed_backfill_job_users_idx ON feed_backfill_job (user_a_id, user_b_id);
CREATE INDEX feed_backfill_job_status_idx ON feed_backfill_job (status);
CREATE INDEX feed_backfill_job_created_idx ON feed_backfill_job (created_at);

DROP INDEX feed_entry_workflow_key_idx;
ALTER TABLE feed_entry DROP COLUMN created_by_workflow_key;
ALTER TABLE feed_entry RENAME COLUMN created_at TO post_created_at;
ALTER TABLE feed_entry ADD COLUMN source_type varchar(16) NOT NULL DEFAULT 'FRIEND';
ALTER TABLE feed_entry ADD COLUMN inserted_at timestamptz NOT NULL DEFAULT now();
ALTER TABLE feed_entry ADD COLUMN backfill_job_id uuid REFERENCES feed_backfill_job (id);
ALTER TABLE feed_entry ADD COLUMN score numeric(12, 6) NOT NULL DEFAULT 0.2;
ALTER TABLE feed_entry ADD COLUMN rank_key double precision;
UPDATE feed_entry SET rank_key = extract(epoch FROM post_created_at) + 0.2 * 259200;
ALTER TABLE feed_entry ALTER COLUMN rank_key SET NOT NULL;

CREATE INDEX feed_entry_rank_idx ON feed_entry (user_id, rank_key DESC, post_id DESC);
CREATE INDEX feed_entry_user_author_idx ON feed_entry (user_id, author_id);
CREATE INDEX feed_entry_post_idx ON feed_entry (post_id);
CREATE INDEX feed_entry_author_idx ON feed_entry (author_id);
CREATE INDEX feed_entry_job_idx ON feed_entry (backfill_job_id);

CREATE TABLE system_feed_entry (
    post_id         uuid           PRIMARY KEY,
    author_id       uuid           NOT NULL,
    post_created_at timestamptz    NOT NULL,
    engagement      integer        NOT NULL DEFAULT 0,
    score           numeric(12, 6) NOT NULL DEFAULT 0.3,
    calculated_at   timestamptz    NOT NULL DEFAULT now(),
    expires_at      timestamptz
);
CREATE INDEX system_feed_rank_idx ON system_feed_entry (score DESC, post_created_at DESC, post_id DESC);
CREATE INDEX system_feed_author_idx ON system_feed_entry (author_id);
CREATE INDEX system_feed_expires_idx ON system_feed_entry (expires_at);

DROP TABLE blocked_user;
CREATE TABLE blocked_pair (
    blocker_id uuid NOT NULL,
    blocked_id uuid NOT NULL,
    PRIMARY KEY (blocker_id, blocked_id)
);
