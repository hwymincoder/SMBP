-- Bảng inbox (thư viện hwymin-messaging): PK (event_id, consumer) bảo đảm mỗi event chỉ gửi email một lần.
CREATE TABLE consumed_event (
    event_id    uuid        NOT NULL,
    consumer    text        NOT NULL,
    consumed_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (event_id, consumer)
);
