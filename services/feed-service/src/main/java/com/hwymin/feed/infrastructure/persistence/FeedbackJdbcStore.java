package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.repository.FeedbackStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
class FeedbackJdbcStore implements FeedbackStore {

	private final JdbcTemplate jdbc;

	FeedbackJdbcStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<UUID> authorOf(UUID viewerId, UUID postId) {
		return jdbc.queryForList("""
				SELECT author_id FROM post_stats WHERE post_id = ?
				UNION ALL
				SELECT author_id FROM feed_entry WHERE user_id = ? AND post_id = ?
				LIMIT 1""", UUID.class, postId, viewerId, postId).stream().findFirst();
	}

	@Override
	public boolean add(UUID viewerId, UUID postId, Type type) {
		return jdbc.update("""
				INSERT INTO feed_feedback (viewer_id, post_id, type) VALUES (?, ?, ?) ON CONFLICT DO NOTHING""", viewerId,
				postId, type.name()) == 1;
	}

	@Override
	public boolean remove(UUID viewerId, UUID postId, Type type) {
		return jdbc.update("DELETE FROM feed_feedback WHERE viewer_id = ? AND post_id = ? AND type = ?", viewerId, postId,
				type.name()) == 1;
	}

	@Override
	public void snooze(UUID viewerId, UUID authorId, Instant until) {
		jdbc.update("""
				INSERT INTO author_snooze (viewer_id, author_id, until) VALUES (?, ?, ?)
				ON CONFLICT (viewer_id, author_id) DO UPDATE SET until = EXCLUDED.until, created_at = now()""", viewerId,
				authorId, Timestamp.from(until));
	}

	@Override
	public boolean unsnooze(UUID viewerId, UUID authorId) {
		return jdbc.update("DELETE FROM author_snooze WHERE viewer_id = ? AND author_id = ?", viewerId, authorId) == 1;
	}
}
