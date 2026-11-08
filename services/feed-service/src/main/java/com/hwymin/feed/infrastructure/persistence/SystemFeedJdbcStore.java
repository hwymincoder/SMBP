package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.repository.SystemFeedStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
class SystemFeedJdbcStore implements SystemFeedStore {

	private static final Duration LIFETIME = Duration.ofDays(7);

	private static final RowMapper<SystemEntry> ROWS = (rs, i) -> new SystemEntry(rs.getObject("post_id", UUID.class),
			rs.getObject("author_id", UUID.class), rs.getTimestamp("post_created_at").toInstant(), rs.getDouble("score"));

	private final JdbcTemplate jdbc;

	SystemFeedJdbcStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void add(UUID postId, UUID authorId, Instant postCreatedAt) {
		jdbc.update("""
				INSERT INTO system_feed_entry (post_id, author_id, post_created_at, expires_at) VALUES (?, ?, ?, ?)
				ON CONFLICT (post_id) DO NOTHING""", postId, authorId, Timestamp.from(postCreatedAt),
				Timestamp.from(postCreatedAt.plus(LIFETIME)));
	}

	@Override
	public void remove(UUID postId) {
		jdbc.update("DELETE FROM system_feed_entry WHERE post_id = ?", postId);
	}

	@Override
	public void addEngagement(UUID postId, int delta) {
		jdbc.update("UPDATE system_feed_entry SET engagement = GREATEST(engagement + ?, 0) WHERE post_id = ?", delta,
				postId);
	}

	@Override
	public int refreshScores() {
		jdbc.update("DELETE FROM system_feed_entry WHERE expires_at < now()");
		return jdbc.update("""
				UPDATE system_feed_entry SET calculated_at = now(), score = round(((0.3 + 0.7 * engagement / (engagement + 20.0))
				    * power(0.5, extract(epoch FROM now() - post_created_at) / 3600 / 72))::numeric, 6)""");
	}

	@Override
	public List<SystemEntry> page(Double beforeScore, Instant beforeCreatedAt, UUID beforePost, int limit) {
		if (beforeScore == null) {
			return jdbc.query("""
					SELECT * FROM system_feed_entry ORDER BY score DESC, post_created_at DESC, post_id DESC LIMIT ?""",
					ROWS, limit);
		}
		return jdbc.query("""
				SELECT * FROM system_feed_entry WHERE (score, post_created_at, post_id) < (?, ?, ?)
				ORDER BY score DESC, post_created_at DESC, post_id DESC LIMIT ?""", ROWS, BigDecimal.valueOf(beforeScore),
				Timestamp.from(beforeCreatedAt), beforePost, limit);
	}
}
