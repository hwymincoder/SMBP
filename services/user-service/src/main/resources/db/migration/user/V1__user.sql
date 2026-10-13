CREATE TABLE users (
    id             uuid         PRIMARY KEY,
    email          varchar(255) NOT NULL UNIQUE,
    password_hash  varchar(255) NOT NULL,
    display_name   varchar(255),
    bio            text,
    avatar_url     varchar(500),
    user_type      varchar(20)  NOT NULL,
    status         varchar(20)  NOT NULL,
    email_verified boolean      NOT NULL DEFAULT false,
    created_at     timestamptz  NOT NULL,
    updated_at     timestamptz  NOT NULL
);

-- FK được phép vì hai bảng cùng userdb (luật chỉ cấm FK xuyên database)
CREATE TABLE refresh_token (
    id         uuid         PRIMARY KEY,
    user_id    uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash varchar(255) NOT NULL UNIQUE,
    device_id  varchar(255),
    expired_at timestamptz  NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz  NOT NULL
);
CREATE INDEX refresh_token_user_idx ON refresh_token (user_id);

-- Outbox (thư viện hwymin-messaging): cùng schema với post-service. OutboxPublisher chỉ quét các dòng chưa publish.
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
