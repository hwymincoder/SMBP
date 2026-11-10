-- post_id, author_id, deleted_by, media_id KHÔNG có khoá ngoại: bài viết ở postdb, người dùng ở userdb, media ở
-- service khác (DB khác). Chỉ có khoá ngoại giữa các bảng TRONG commentdb.
CREATE TABLE comments (
    id            uuid        PRIMARY KEY,
    post_id       uuid        NOT NULL,
    author_id     uuid        NOT NULL,
    -- NULL = bình luận gốc; khác NULL = trả lời bình luận parent_id.
    parent_id     uuid        REFERENCES comments (id),
    content       text        NOT NULL,
    -- Danh sách user id được nhắc tới (@mention), dạng mảng JSON.
    mentions      jsonb       NOT NULL DEFAULT '[]'::jsonb,
    reply_count   integer     NOT NULL DEFAULT 0 CHECK (reply_count >= 0),
    is_edited     boolean     NOT NULL DEFAULT false,
    edited_at     timestamptz,
    -- Xoá mềm: giữ dòng để các reply bên dưới không mất cha.
    is_deleted    boolean     NOT NULL DEFAULT false,
    delete_reason varchar(20),
    deleted_at    timestamptz,
    deleted_by    uuid,
    -- Optimistic locking (@Version) khi sửa/xoá đồng thời.
    version       integer     NOT NULL DEFAULT 0,
    created_at    timestamptz NOT NULL,
    updated_at    timestamptz NOT NULL
);

-- Truy vấn chính của service là "lấy bình luận của MỘT bài viết, theo thứ tự thời gian".
CREATE INDEX comments_post_created_idx ON comments (post_id, created_at);
-- Lấy các reply của một bình luận; chỉ đánh chỉ mục dòng là reply.
CREATE INDEX comments_parent_created_idx ON comments (parent_id, created_at) WHERE parent_id IS NOT NULL;

CREATE TABLE comment_media (
    id         uuid          PRIMARY KEY,
    comment_id uuid          NOT NULL REFERENCES comments (id) ON DELETE CASCADE,
    media_id   uuid          NOT NULL,
    url        varchar(1000) NOT NULL,
    media_type varchar(20)   NOT NULL,
    width      integer,
    height     integer,
    sort_order smallint      NOT NULL,
    created_at timestamptz   NOT NULL
);

CREATE INDEX comment_media_comment_idx ON comment_media (comment_id, sort_order);

-- Số bình luận của mỗi bài viết, đọc nhanh thay vì COUNT(*) trên bảng comments.
CREATE TABLE post_comment_stats (
    post_id       uuid        PRIMARY KEY,
    comment_count integer     NOT NULL DEFAULT 0 CHECK (comment_count >= 0),
    updated_at    timestamptz NOT NULL
);

-- Bảng outbox theo ĐÚNG entity OutboxEvent của hwymin-messaging (giống post-service), KHÔNG theo cột trong sơ đồ
-- (status/retry_count/sent_at): OutboxPublisher của thư viện đọc published_at/attempts/partition_key.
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

-- Chỉ đánh chỉ mục các dòng CHƯA publish: publisher chỉ quét tập này, và nó luôn nhỏ dù bảng lớn dần.
CREATE INDEX outbox_event_unpublished_idx ON outbox_event (occurred_at, id) WHERE published_at IS NULL;
