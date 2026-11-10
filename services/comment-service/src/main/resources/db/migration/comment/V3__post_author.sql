ALTER TABLE comments ADD COLUMN post_author_id uuid;
CREATE INDEX comments_affinity_idx ON comments (author_id, post_author_id, created_at);
