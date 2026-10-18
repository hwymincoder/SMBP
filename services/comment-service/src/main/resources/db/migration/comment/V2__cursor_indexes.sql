-- Phân trang bằng cursor (created_at, id): index phải có đủ cả hai cột để "(created_at, id) > (?, ?)" đi thẳng
-- vào index, kể cả khi nhiều bình luận trùng created_at. Index của V1 thiếu id nên thay bằng hai index dưới đây.
DROP INDEX comments_post_created_idx;
DROP INDEX comments_parent_created_idx;

-- C-03: bình luận gốc của một bài viết.
CREATE INDEX comments_post_root_idx ON comments (post_id, created_at, id) WHERE parent_id IS NULL;

-- C-04: reply của một bình luận.
CREATE INDEX comments_parent_idx ON comments (parent_id, created_at, id) WHERE parent_id IS NOT NULL;
