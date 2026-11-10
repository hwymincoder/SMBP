CREATE TABLE reactions (
    id              uuid        PRIMARY KEY,
    user_id         uuid        NOT NULL,
    target_id       uuid        NOT NULL,
    target_type     varchar(16) NOT NULL,
    target_owner_id uuid        NOT NULL,
    reaction_type   varchar(16) NOT NULL,
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    UNIQUE (user_id, target_id, target_type)
);
CREATE INDEX reactions_target_idx ON reactions (target_type, target_id);
CREATE INDEX reactions_affinity_idx ON reactions (user_id, target_owner_id, created_at);

CREATE TABLE outbox_event (
    id             uuid        PRIMARY KEY,
    aggregate_type text        NOT NULL,
    aggregate_id   text        NOT NULL,
    event_type     text        NOT NULL,
    partition_key  text        NOT NULL,
    payload        jsonb       NOT NULL,
    occurred_at    timestamptz NOT NULL,
    published_at   timestamptz,
    attempts       integer     NOT NULL DEFAULT 0
);
CREATE INDEX outbox_event_unpublished_idx ON outbox_event (occurred_at, id) WHERE published_at IS NULL;
