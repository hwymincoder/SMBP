ALTER TABLE post ALTER COLUMN content DROP NOT NULL;
ALTER TABLE post ADD COLUMN visibility varchar(16) NOT NULL DEFAULT 'PUBLIC';
ALTER TABLE post ADD COLUMN status varchar(16) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE post ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now();
ALTER TABLE post ADD COLUMN deleted_at timestamptz;
ALTER TABLE post ALTER COLUMN created_at SET DEFAULT now();

CREATE INDEX post_author_created_idx ON post (author_id, created_at DESC, id DESC);
CREATE INDEX post_status_visibility_idx ON post (status, visibility, created_at, id);

CREATE TABLE media (
    id           uuid          PRIMARY KEY,
    owner_id     uuid          NOT NULL,
    object_key   varchar(255)  NOT NULL UNIQUE,
    url          varchar(1000) NOT NULL,
    media_type   varchar(16)   NOT NULL,
    content_type varchar(64)   NOT NULL,
    size_bytes   bigint        NOT NULL,
    created_at   timestamptz   NOT NULL DEFAULT now()
);
CREATE INDEX media_owner_idx ON media (owner_id);

CREATE TABLE post_media (
    id            uuid        PRIMARY KEY,
    post_id       uuid        NOT NULL REFERENCES post (id) ON DELETE CASCADE,
    media_id      uuid        NOT NULL UNIQUE,
    media_type    varchar(16) NOT NULL,
    display_order smallint    NOT NULL DEFAULT 0,
    alt_text      text,
    created_at    timestamptz NOT NULL DEFAULT now(),
    UNIQUE (post_id, display_order)
);

CREATE TABLE story (
    id         uuid        PRIMARY KEY,
    author_id  uuid        NOT NULL,
    caption    text,
    visibility varchar(16) NOT NULL DEFAULT 'FRIENDS',
    created_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    deleted_at timestamptz
);
CREATE INDEX story_author_expires_idx ON story (author_id, expires_at);
CREATE INDEX story_expires_idx ON story (expires_at);

CREATE TABLE story_media (
    id         uuid        PRIMARY KEY,
    story_id   uuid        NOT NULL UNIQUE REFERENCES story (id) ON DELETE CASCADE,
    media_id   uuid        NOT NULL UNIQUE,
    media_type varchar(16) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
