CREATE TABLE post_stats (
    post_id            uuid             PRIMARY KEY,
    author_id          uuid             NOT NULL,
    visibility         varchar(16),
    post_created_at    timestamptz      NOT NULL DEFAULT now(),
    media_count        integer,
    content_length     integer          NOT NULL DEFAULT 0,
    format             varchar(16)      NOT NULL DEFAULT 'TEXT',
    bait               boolean          NOT NULL DEFAULT false,
    reaction_count     integer          NOT NULL DEFAULT 0,
    comment_count      integer          NOT NULL DEFAULT 0,
    velocity           double precision NOT NULL DEFAULT 0,
    velocity_at        timestamptz      NOT NULL DEFAULT now(),
    impression_count   integer          NOT NULL DEFAULT 0,
    hide_count         integer          NOT NULL DEFAULT 0,
    report_count       integer          NOT NULL DEFAULT 0,
    last_engagement_at timestamptz
);
CREATE INDEX post_stats_discovery_idx ON post_stats (visibility, post_created_at DESC);
CREATE INDEX post_stats_author_idx ON post_stats (author_id);
CREATE INDEX post_stats_unsynced_idx ON post_stats (post_id) WHERE visibility IS NULL OR media_count IS NULL;

INSERT INTO post_stats (post_id, author_id, post_created_at, reaction_count)
SELECT post_id, author_id, post_created_at, 0 FROM system_feed_entry
ON CONFLICT (post_id) DO NOTHING;
INSERT INTO post_stats (post_id, author_id, post_created_at)
SELECT DISTINCT ON (post_id) post_id, author_id, post_created_at FROM feed_entry
ON CONFLICT (post_id) DO NOTHING;

CREATE TABLE post_engager (
    post_id       uuid        NOT NULL,
    user_id       uuid        NOT NULL,
    reacted       boolean     NOT NULL DEFAULT false,
    comment_count integer     NOT NULL DEFAULT 0,
    last_at       timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (post_id, user_id)
);
CREATE INDEX post_engager_user_idx ON post_engager (user_id);

CREATE TABLE user_author_affinity (
    viewer_id             uuid             NOT NULL,
    author_id             uuid             NOT NULL,
    score                 double precision NOT NULL DEFAULT 0,
    negative              double precision NOT NULL DEFAULT 0,
    impressions_no_engage integer          NOT NULL DEFAULT 0,
    updated_at            timestamptz      NOT NULL DEFAULT now(),
    PRIMARY KEY (viewer_id, author_id)
);
CREATE INDEX user_author_affinity_author_idx ON user_author_affinity (author_id, viewer_id);

CREATE TABLE user_format_affinity (
    viewer_id   uuid        NOT NULL,
    format      varchar(16) NOT NULL,
    impressions integer     NOT NULL DEFAULT 0,
    engagements integer     NOT NULL DEFAULT 0,
    dwell_ms    bigint      NOT NULL DEFAULT 0,
    PRIMARY KEY (viewer_id, format)
);

CREATE TABLE feed_impression (
    viewer_id     uuid             NOT NULL,
    post_id       uuid             NOT NULL,
    author_id     uuid             NOT NULL,
    format        varchar(16)      NOT NULL DEFAULT 'TEXT',
    session_id    uuid             NOT NULL,
    position      integer          NOT NULL,
    source        varchar(16)      NOT NULL,
    served_at     timestamptz      NOT NULL DEFAULT now(),
    features      jsonb            NOT NULL,
    reasons       jsonb            NOT NULL DEFAULT '[]',
    model_version varchar(64)      NOT NULL,
    score         double precision NOT NULL,
    seen_at       timestamptz,
    dwell_ms      bigint           NOT NULL DEFAULT 0,
    clicked_at    timestamptz,
    reacted_at    timestamptz,
    commented_at  timestamptz,
    hidden_at     timestamptz,
    PRIMARY KEY (viewer_id, post_id)
);
CREATE INDEX feed_impression_session_idx ON feed_impression (session_id);
CREATE INDEX feed_impression_seen_idx ON feed_impression (seen_at) WHERE seen_at IS NOT NULL;
CREATE INDEX feed_impression_post_idx ON feed_impression (post_id);

CREATE TABLE feed_feedback (
    viewer_id  uuid        NOT NULL,
    post_id    uuid        NOT NULL,
    type       varchar(16) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (viewer_id, post_id, type)
);
CREATE INDEX feed_feedback_post_idx ON feed_feedback (post_id);

CREATE TABLE author_snooze (
    viewer_id  uuid        NOT NULL,
    author_id  uuid        NOT NULL,
    until      timestamptz NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (viewer_id, author_id)
);

CREATE TABLE ranking_model (
    id         bigserial        PRIMARY KEY,
    head       varchar(16)      NOT NULL,
    version    integer          NOT NULL,
    bias       double precision NOT NULL,
    weights    jsonb            NOT NULL,
    samples    integer          NOT NULL,
    positives  integer          NOT NULL,
    logloss    double precision NOT NULL,
    auc        double precision NOT NULL,
    trained_at timestamptz      NOT NULL DEFAULT now(),
    active     boolean          NOT NULL DEFAULT false,
    UNIQUE (head, version)
);
CREATE UNIQUE INDEX ranking_model_active_idx ON ranking_model (head) WHERE active;

DROP TABLE system_feed_entry;
DROP INDEX feed_entry_rank_idx;
ALTER TABLE feed_entry DROP COLUMN rank_key;
CREATE INDEX feed_entry_recent_idx ON feed_entry (user_id, post_created_at DESC);
