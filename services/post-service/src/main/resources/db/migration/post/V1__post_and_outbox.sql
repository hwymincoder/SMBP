CREATE TABLE post (
    id         uuid        PRIMARY KEY,
    author_id  uuid        NOT NULL,
    content    text        NOT NULL,
    created_at timestamptz NOT NULL
);

CREATE TABLE outbox_event (
    id            uuid        PRIMARY KEY,
    aggregate_type text       NOT NULL,
    aggregate_id  text        NOT NULL,
    event_type    text        NOT NULL,
    -- Khoá partition Kafka. Thêm ngoài danh sách cột tối thiểu vì publisher không đọc payload nên không tự suy ra
    -- được khoá; producer phải ghi rõ (post.created: khoá = author_id, không phải id bài viết).
    partition_key text        NOT NULL,
    payload       jsonb       NOT NULL,
    occurred_at   timestamptz NOT NULL,
    published_at  timestamptz,
    attempts      integer     NOT NULL DEFAULT 0
);

-- Chỉ đánh chỉ mục các dòng CHƯA publish: publisher chỉ quét tập này, và nó luôn nhỏ dù bảng lớn dần.
CREATE INDEX outbox_event_unpublished_idx ON outbox_event (occurred_at, id) WHERE published_at IS NULL;
