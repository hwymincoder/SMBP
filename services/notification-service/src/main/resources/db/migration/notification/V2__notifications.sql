CREATE TABLE notifications (
    id            uuid         PRIMARY KEY,
    recipient_id  uuid         NOT NULL,
    last_actor_id uuid         NOT NULL,
    actor_count   integer      NOT NULL DEFAULT 1,
    type          varchar(32)  NOT NULL,
    subject_type  varchar(16)  NOT NULL,
    subject_id    uuid         NOT NULL,
    payload       jsonb,
    group_key     varchar(255) NOT NULL UNIQUE,
    read_at       timestamptz,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX notifications_recipient_idx ON notifications (recipient_id, updated_at DESC, id DESC);
CREATE INDEX notifications_unread_idx ON notifications (recipient_id) WHERE read_at IS NULL;

CREATE TABLE notification_actors (
    notification_id uuid        NOT NULL REFERENCES notifications (id) ON DELETE CASCADE,
    actor_id        uuid        NOT NULL,
    acted_at        timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (notification_id, actor_id)
);
