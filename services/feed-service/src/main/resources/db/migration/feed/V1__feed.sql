-- Toàn bộ bảng ở đây thuộc feeddb. Không có bảng post và không có khoá ngoại tới postdb: post_id/author_id chỉ là
-- UUID nhận từ event (không thể FK xuyên database, và cũng không nên: hai service phải đổi schema độc lập).

CREATE TABLE follower (
    follower_id uuid NOT NULL,
    followee_id uuid NOT NULL,
    PRIMARY KEY (follower_id, followee_id)
);

-- Fan-out tra theo followee_id ("ai theo dõi tác giả này"), ngược với thứ tự khoá chính.
CREATE INDEX follower_followee_idx ON follower (followee_id);

CREATE TABLE feed_entry (
    user_id    uuid        NOT NULL,
    post_id    uuid        NOT NULL,
    author_id  uuid        NOT NULL,
    created_at timestamptz NOT NULL,
    PRIMARY KEY (user_id, post_id)
);

-- Bảng inbox: PK (event_id, consumer) là thứ bảo đảm mỗi handler xử lý mỗi event đúng một lần.
CREATE TABLE consumed_event (
    event_id    uuid        NOT NULL,
    consumer    text        NOT NULL,
    consumed_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (event_id, consumer)
);

-- DỮ LIỆU MẪU cho bài học/test (UUID cố định để test dùng lại): u1 có hai follower là u2 và u3.
-- Service thật không seed dữ liệu trong migration.
--   u1 = 11111111-1111-1111-1111-111111111111
--   u2 = 22222222-2222-2222-2222-222222222222
--   u3 = 33333333-3333-3333-3333-333333333333
INSERT INTO follower (follower_id, followee_id) VALUES
    ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111'),
    ('33333333-3333-3333-3333-333333333333', '11111111-1111-1111-1111-111111111111');
