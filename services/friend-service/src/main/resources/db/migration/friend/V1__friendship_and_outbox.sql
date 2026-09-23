CREATE TABLE friendship (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL,
    friend_id  uuid        NOT NULL,
    created_at timestamptz NOT NULL,
    -- Một cặp (user_id, friend_id) chỉ kết bạn một lần; DB tự chặn bằng ràng buộc này thay vì code tự SELECT rồi
    -- INSERT (có khe hở race condition nếu hai request kết bạn cùng lúc).
    UNIQUE (user_id, friend_id)
);

CREATE TABLE outbox_event (
    id            uuid        PRIMARY KEY,
    aggregate_type text       NOT NULL,
    aggregate_id  text        NOT NULL,
    event_type    text        NOT NULL,
    -- Khoá partition Kafka. Thêm ngoài danh sách cột tối thiểu vì publisher không đọc payload nên không tự suy ra
    -- được khoá; producer phải ghi rõ (friendship.created: khoá = user_id, người thực hiện hành động kết bạn).
    partition_key text        NOT NULL,
    payload       jsonb       NOT NULL,
    occurred_at   timestamptz NOT NULL,
    published_at  timestamptz,
    attempts      integer     NOT NULL DEFAULT 0
);

-- Chỉ đánh chỉ mục các dòng CHƯA publish: publisher chỉ quét tập này, và nó luôn nhỏ dù bảng lớn dần.
CREATE INDEX outbox_event_unpublished_idx ON outbox_event (occurred_at, id) WHERE published_at IS NULL;
