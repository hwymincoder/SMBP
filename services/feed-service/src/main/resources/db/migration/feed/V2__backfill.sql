-- Key của process instance (workflow) Zeebe đã TẠO ra dòng này. NULL = dòng do fan-out bình thường (post.created) hoặc
-- do workflow khác. Đây là ranh giới cho compensation: chỉ hoàn tác đúng những dòng mang key của workflow đó.
ALTER TABLE feed_entry ADD COLUMN created_by_workflow_key bigint;

-- Compensation xoá theo key này; chỉ đánh chỉ mục các dòng có key (đa số dòng là NULL).
CREATE INDEX feed_entry_workflow_key_idx ON feed_entry (created_by_workflow_key)
    WHERE created_by_workflow_key IS NOT NULL;

-- Người dùng đang bị khoá: không được nhận backfill. Bảng rỗng, không seed; ai/khi nào bị khoá là việc của service khác.
CREATE TABLE blocked_user (
    user_id uuid PRIMARY KEY
);
