package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.ranking.RankingPolicy;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
class FeedEntryJdbcStore implements FeedEntryStore {

	private static final String INSERT = """
			INSERT INTO feed_entry (user_id, post_id, author_id, source_type, post_created_at, score, rank_key, backfill_job_id)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?)
			ON CONFLICT (user_id, post_id) DO NOTHING""";

	private static final RowMapper<Entry> ROWS = (rs, i) -> new Entry(rs.getObject("post_id", UUID.class),
			rs.getObject("author_id", UUID.class), rs.getString("source_type"),
			rs.getTimestamp("post_created_at").toInstant(), rs.getDouble("rank_key"));

	private final JdbcTemplate jdbc;

	FeedEntryJdbcStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void insertRealtime(UUID userId, UUID postId, UUID authorId, String sourceType, Instant postCreatedAt) {
		jdbc.update(INSERT, userId, postId, authorId, sourceType, Timestamp.from(postCreatedAt),
				RankingPolicy.REALTIME_SCORE, RankingPolicy.rankKey(postCreatedAt, RankingPolicy.REALTIME_SCORE), null);
	}

	@Override
	public void insertRealtime(Collection<UUID> userIds, UUID postId, UUID authorId, Instant postCreatedAt) {
		double rankKey = RankingPolicy.rankKey(postCreatedAt, RankingPolicy.REALTIME_SCORE);
		List<Object[]> batch = new ArrayList<>(userIds.size());
		for (UUID userId : userIds) {
			batch.add(new Object[] { userId, postId, authorId, "FRIEND", Timestamp.from(postCreatedAt),
					RankingPolicy.REALTIME_SCORE, rankKey, null });
		}
		jdbc.batchUpdate(INSERT, batch);
	}

	@Override
	public int insertBackfill(UUID userId, UUID authorId, List<RankingPolicy.Ranked> posts, UUID jobId) {
		int inserted = 0;
		for (RankingPolicy.Ranked post : posts) {
			inserted += jdbc.update(INSERT, userId, post.postId(), authorId, "FRIEND", Timestamp.from(post.createdAt()),
					post.score(), post.rankKey(), jobId);
		}
		return inserted;
	}

	@Override
	public List<UUID> deleteByPost(UUID postId) {
		return jdbc.queryForList("DELETE FROM feed_entry WHERE post_id = ? RETURNING user_id", UUID.class, postId);
	}

	@Override
	public List<UUID> deleteByPostExceptAuthor(UUID postId, UUID authorId) {
		return jdbc.queryForList("DELETE FROM feed_entry WHERE post_id = ? AND user_id <> ? RETURNING user_id",
				UUID.class, postId, authorId);
	}

	@Override
	public void deleteBetween(UUID a, UUID b) {
		jdbc.update("DELETE FROM feed_entry WHERE (user_id = ? AND author_id = ?) OR (user_id = ? AND author_id = ?)", a,
				b, b, a);
	}

	@Override
	public int deleteByJob(UUID jobId) {
		return jdbc.update("DELETE FROM feed_entry WHERE backfill_job_id = ?", jobId);
	}

	@Override
	public List<Entry> page(UUID userId, Double beforeRank, UUID beforePost, int limit) {
		if (beforeRank == null) {
			return jdbc.query("SELECT * FROM feed_entry WHERE user_id = ? ORDER BY rank_key DESC, post_id DESC LIMIT ?",
					ROWS, userId, limit);
		}
		return jdbc.query("""
				SELECT * FROM feed_entry WHERE user_id = ? AND (rank_key, post_id) < (?, ?)
				ORDER BY rank_key DESC, post_id DESC LIMIT ?""", ROWS, userId, beforeRank, beforePost, limit);
	}
}
