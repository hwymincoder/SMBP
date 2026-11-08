CREATE TABLE friend_request (
    id           uuid        PRIMARY KEY,
    requester_id uuid        NOT NULL,
    addressee_id uuid        NOT NULL,
    status       text        NOT NULL,
    created_at   timestamptz NOT NULL,
    responded_at timestamptz,
    CHECK (requester_id <> addressee_id)
);
CREATE UNIQUE INDEX friend_request_one_pending_idx
    ON friend_request (LEAST(requester_id, addressee_id), GREATEST(requester_id, addressee_id))
    WHERE status = 'PENDING';
CREATE INDEX friend_request_incoming_idx ON friend_request (addressee_id, created_at DESC, id DESC)
    WHERE status = 'PENDING';
CREATE INDEX friend_request_outgoing_idx ON friend_request (requester_id, created_at DESC, id DESC)
    WHERE status = 'PENDING';

ALTER TABLE friendship ADD COLUMN friend_request_id uuid REFERENCES friend_request (id);
CREATE INDEX friendship_list_idx ON friendship (user_id, created_at DESC, id DESC);

INSERT INTO friendship (id, user_id, friend_id, created_at)
SELECT gen_random_uuid(), friend_id, user_id, created_at FROM friendship
ON CONFLICT (user_id, friend_id) DO NOTHING;

CREATE TABLE user_block (
    id         uuid        PRIMARY KEY,
    blocker_id uuid        NOT NULL,
    blocked_id uuid        NOT NULL,
    created_at timestamptz NOT NULL,
    UNIQUE (blocker_id, blocked_id)
);
CREATE INDEX user_block_blocked_idx ON user_block (blocked_id);
