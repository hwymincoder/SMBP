package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.repository.RankingSignalStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
class RankingSignalJdbcStore implements RankingSignalStore {

	static final String AFFINITY_DECAY = "power(0.5, extract(epoch FROM now() - user_author_affinity.updated_at) / 2592000)";
	static final String VELOCITY_DECAY = "power(0.5, extract(epoch FROM now() - post_stats.velocity_at) / 21600)";

	private static final String UPSERT_POST = """
			INSERT INTO post_stats (post_id, author_id, visibility, post_created_at, media_count, content_length, format, bait)
			VALUES (?, ?, ?::varchar, coalesce(?::timestamptz, now()), ?::integer, coalesce(?::integer, 0),
			        coalesce(?::varchar, 'TEXT'), coalesce(?::boolean, false))
			ON CONFLICT (post_id) DO UPDATE SET
			    author_id = EXCLUDED.author_id,
			    visibility = coalesce(?::varchar, post_stats.visibility),
			    post_created_at = coalesce(?::timestamptz, post_stats.post_created_at),
			    media_count = coalesce(?::integer, post_stats.media_count),
			    content_length = coalesce(?::integer, post_stats.content_length),
			    format = coalesce(?::varchar, post_stats.format),
			    bait = coalesce(?::boolean, post_stats.bait)""";

	private final JdbcTemplate jdbc;

	RankingSignalJdbcStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void upsertPost(PostMeta m) {
		Timestamp created = m.createdAt() == null ? null : Timestamp.from(m.createdAt());
		jdbc.update(UPSERT_POST, m.postId(), m.authorId(), m.visibility(), created, m.mediaCount(), m.contentLength(),
				m.format(), m.bait(), m.visibility(), created, m.mediaCount(), m.contentLength(), m.format(), m.bait());
	}

	@Override
	public void syncPost(PostMeta meta, long reactions, long comments) {
		upsertPost(meta);
		jdbc.update("""
				UPDATE post_stats SET reaction_count = GREATEST(reaction_count, ?), comment_count = GREATEST(comment_count, ?),
				    media_count = coalesce(media_count, 0)
				WHERE post_id = ?""", reactions, comments, meta.postId());
	}

	@Override
	public List<UUID> unsyncedPosts(int limit) {
		return jdbc.queryForList("""
				SELECT post_id FROM (
				    SELECT post_id, post_created_at FROM post_stats WHERE visibility IS NULL OR media_count IS NULL
				    UNION
				    SELECT DISTINCT e.post_id, e.post_created_at FROM feed_entry e
				    WHERE NOT EXISTS (SELECT 1 FROM post_stats ps WHERE ps.post_id = e.post_id)
				) missing ORDER BY post_created_at DESC LIMIT ?""", UUID.class, limit);
	}

	@Override
	public void deletePost(UUID postId) {
		jdbc.update("DELETE FROM post_engager WHERE post_id = ?", postId);
		jdbc.update("DELETE FROM post_stats WHERE post_id = ?", postId);
	}

	@Override
	public void addReaction(UUID postId, UUID authorId, int delta, double velocity, Instant at) {
		engagement(postId, authorId, "reaction_count", delta, velocity, at);
	}

	@Override
	public void addComment(UUID postId, UUID authorId, int delta, double velocity, Instant at) {
		engagement(postId, authorId, "comment_count", delta, velocity, at);
	}

	private void engagement(UUID postId, UUID authorId, String column, int delta, double velocity, Instant at) {
		Timestamp when = delta > 0 ? Timestamp.from(at) : null;
		jdbc.update("""
				INSERT INTO post_stats (post_id, author_id, %1$s, velocity, last_engagement_at)
				VALUES (?, ?, GREATEST(?, 0), GREATEST(?, 0), ?::timestamptz)
				ON CONFLICT (post_id) DO UPDATE SET
				    %1$s = GREATEST(post_stats.%1$s + ?, 0),
				    velocity = GREATEST(post_stats.velocity * %2$s + ?, 0),
				    velocity_at = now(),
				    last_engagement_at = GREATEST(post_stats.last_engagement_at, ?::timestamptz)"""
				.formatted(column, VELOCITY_DECAY), postId, authorId, delta, velocity, when, delta, velocity, when);
	}

	@Override
	public void addFeedbackCounts(UUID postId, int hides, int reports) {
		jdbc.update("""
				UPDATE post_stats SET hide_count = GREATEST(hide_count + ?, 0), report_count = GREATEST(report_count + ?, 0)
				WHERE post_id = ?""", hides, reports, postId);
	}

	@Override
	public void addImpression(UUID postId) {
		jdbc.update("UPDATE post_stats SET impression_count = impression_count + 1 WHERE post_id = ?", postId);
	}

	@Override
	public void markEngager(UUID postId, UUID userId, Boolean reacted, int commentDelta, Instant at) {
		Timestamp when = Timestamp.from(at);
		jdbc.update("""
				INSERT INTO post_engager (post_id, user_id, reacted, comment_count, last_at)
				VALUES (?, ?, coalesce(?::boolean, false), GREATEST(?, 0), ?)
				ON CONFLICT (post_id, user_id) DO UPDATE SET
				    reacted = coalesce(?::boolean, post_engager.reacted),
				    comment_count = GREATEST(post_engager.comment_count + ?, 0),
				    last_at = CASE WHEN coalesce(?::boolean, false) OR ? > 0
				                   THEN GREATEST(post_engager.last_at, ?) ELSE post_engager.last_at END""",
				postId, userId, reacted, commentDelta, when, reacted, commentDelta, reacted, commentDelta, when);
		jdbc.update("DELETE FROM post_engager WHERE post_id = ? AND user_id = ? AND NOT reacted AND comment_count = 0",
				postId, userId);
	}

	@Override
	public void addAffinity(UUID viewerId, UUID authorId, double weight) {
		jdbc.update("""
				INSERT INTO user_author_affinity (viewer_id, author_id, score) VALUES (?, ?, GREATEST(?, 0))
				ON CONFLICT (viewer_id, author_id) DO UPDATE SET
				    score = GREATEST(user_author_affinity.score * %1$s + ?, 0),
				    negative = user_author_affinity.negative * %1$s,
				    impressions_no_engage = CASE WHEN ? > 0 THEN 0 ELSE user_author_affinity.impressions_no_engage END,
				    updated_at = now()""".formatted(AFFINITY_DECAY), viewerId, authorId, weight, weight, weight);
	}

	@Override
	public void addNegative(UUID viewerId, UUID authorId, double weight) {
		jdbc.update("""
				INSERT INTO user_author_affinity (viewer_id, author_id, negative) VALUES (?, ?, GREATEST(?, 0))
				ON CONFLICT (viewer_id, author_id) DO UPDATE SET
				    score = user_author_affinity.score * %1$s,
				    negative = GREATEST(user_author_affinity.negative * %1$s + ?, 0),
				    updated_at = now()""".formatted(AFFINITY_DECAY), viewerId, authorId, weight, weight);
	}

	@Override
	public void addUnengagedImpression(UUID viewerId, UUID authorId) {
		jdbc.update("""
				INSERT INTO user_author_affinity (viewer_id, author_id, impressions_no_engage) VALUES (?, ?, 1)
				ON CONFLICT (viewer_id, author_id) DO UPDATE SET
				    impressions_no_engage = user_author_affinity.impressions_no_engage + 1""", viewerId, authorId);
	}

	@Override
	public void deleteAffinityBetween(UUID a, UUID b) {
		jdbc.update("""
				DELETE FROM user_author_affinity
				WHERE (viewer_id = ? AND author_id = ?) OR (viewer_id = ? AND author_id = ?)""", a, b, b, a);
	}

	@Override
	public void addFormatActivity(UUID viewerId, String format, int impressions, int engagements, long dwellMs) {
		jdbc.update("""
				INSERT INTO user_format_affinity (viewer_id, format, impressions, engagements, dwell_ms) VALUES (?, ?, ?, ?, ?)
				ON CONFLICT (viewer_id, format) DO UPDATE SET
				    impressions = user_format_affinity.impressions + EXCLUDED.impressions,
				    engagements = user_format_affinity.engagements + EXCLUDED.engagements,
				    dwell_ms = user_format_affinity.dwell_ms + EXCLUDED.dwell_ms""", viewerId, format, impressions,
				engagements, dwellMs);
	}

	@Override
	public void addFormatEngagement(UUID viewerId, UUID postId) {
		jdbc.update("""
				INSERT INTO user_format_affinity (viewer_id, format, engagements)
				SELECT ?, format, 1 FROM post_stats WHERE post_id = ?
				ON CONFLICT (viewer_id, format) DO UPDATE SET engagements = user_format_affinity.engagements + 1""",
				viewerId, postId);
	}

	@Override
	public void label(UUID viewerId, UUID postId, Label label) {
		jdbc.update("UPDATE feed_impression SET %1$s = coalesce(%1$s, now()) WHERE viewer_id = ? AND post_id = ?"
				.formatted(column(label)), viewerId, postId);
	}

	@Override
	public void clearLabel(UUID viewerId, UUID postId, Label label) {
		jdbc.update("UPDATE feed_impression SET %s = NULL WHERE viewer_id = ? AND post_id = ?".formatted(column(label)),
				viewerId, postId);
	}

	private static String column(Label label) {
		return switch (label) {
			case REACTED -> "reacted_at";
			case COMMENTED -> "commented_at";
			case HIDDEN -> "hidden_at";
		};
	}
}
