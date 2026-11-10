package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.repository.CandidateStore;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
class CandidateJdbcStore implements CandidateStore {

	private static final String STATS = """
			coalesce(ps.format, 'TEXT') AS format, coalesce(ps.content_length, 0) AS content_length,
			coalesce(ps.bait, false) AS bait, coalesce(ps.reaction_count, 0) AS reactions,
			coalesce(ps.comment_count, 0) AS comments,
			coalesce(ps.velocity * power(0.5, extract(epoch FROM now() - ps.velocity_at) / 21600), 0) AS live_velocity,
			coalesce(ps.impression_count, 0) AS impressions, coalesce(ps.hide_count, 0) AS hides,
			coalesce(ps.report_count, 0) AS reports, i.seen_at""";

	private static final String NOT_DISMISSED = """
			AND NOT EXISTS (SELECT 1 FROM feed_feedback f WHERE f.viewer_id = :viewer AND f.post_id = %1$s.post_id)
			AND NOT EXISTS (SELECT 1 FROM author_snooze s
			                WHERE s.viewer_id = :viewer AND s.author_id = %1$s.author_id AND s.until > now())""";

	private static final String CONNECTED = """
			SELECT e.post_id, e.author_id, e.source_type, e.post_created_at, e.score AS prior, %s
			FROM feed_entry e
			LEFT JOIN post_stats ps ON ps.post_id = e.post_id
			LEFT JOIN feed_impression i ON i.viewer_id = e.user_id AND i.post_id = e.post_id
			WHERE e.user_id = :viewer AND e.post_created_at > :since
			%s
			ORDER BY e.post_created_at DESC LIMIT :limit""".formatted(STATS, NOT_DISMISSED.formatted("e"));

	private static final String SUGGESTED = """
			SELECT ps.post_id, ps.author_id, 'SUGGESTED' AS source_type, ps.post_created_at, 0 AS prior, %s,
			       (SELECT count(*) FROM post_engager pe
			        JOIN follower fo ON fo.followee_id = pe.user_id AND fo.follower_id = :viewer
			        WHERE pe.post_id = ps.post_id) AS friends_engaged
			FROM post_stats ps
			LEFT JOIN feed_impression i ON i.viewer_id = :viewer AND i.post_id = ps.post_id
			WHERE ps.visibility = 'PUBLIC' AND ps.post_created_at > :since AND ps.author_id <> :viewer
			AND NOT EXISTS (SELECT 1 FROM follower f WHERE f.follower_id = :viewer AND f.followee_id = ps.author_id)
			AND NOT EXISTS (SELECT 1 FROM feed_entry fe WHERE fe.user_id = :viewer AND fe.post_id = ps.post_id)
			AND NOT EXISTS (SELECT 1 FROM blocked_pair b
			                WHERE (b.blocker_id = :viewer AND b.blocked_id = ps.author_id)
			                   OR (b.blocker_id = ps.author_id AND b.blocked_id = :viewer))
			%s
			ORDER BY friends_engaged DESC, live_velocity DESC, ps.post_created_at DESC LIMIT :limit"""
			.formatted(STATS, NOT_DISMISSED.formatted("ps"));

	private static final RowMapper<PostRow> POSTS = (rs, i) -> {
		Timestamp seen = rs.getTimestamp("seen_at");
		return new PostRow(rs.getObject("post_id", UUID.class), rs.getObject("author_id", UUID.class),
				rs.getString("source_type"), rs.getTimestamp("post_created_at").toInstant(), rs.getString("format"),
				rs.getInt("content_length"), rs.getBoolean("bait"), rs.getLong("reactions"), rs.getLong("comments"),
				rs.getDouble("live_velocity"), rs.getLong("impressions"), rs.getLong("hides"), rs.getLong("reports"),
				rs.getDouble("prior"), seen == null ? null : seen.toInstant());
	};

	private final NamedParameterJdbcTemplate jdbc;

	CandidateJdbcStore(NamedParameterJdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<PostRow> connected(UUID viewerId, Duration window, int limit) {
		return jdbc.query(CONNECTED, window(viewerId, window, limit), POSTS);
	}

	@Override
	public List<PostRow> suggested(UUID viewerId, Duration window, int limit) {
		return jdbc.query(SUGGESTED, window(viewerId, window, limit), POSTS);
	}

	@Override
	public Map<UUID, AffinityRow> affinities(UUID viewerId, Collection<UUID> authorIds) {
		Map<UUID, AffinityRow> result = new HashMap<>();
		if (authorIds.isEmpty()) {
			return result;
		}
		jdbc.query("""
				SELECT author_id, score * %1$s AS score, negative * %1$s AS negative, impressions_no_engage
				FROM user_author_affinity WHERE viewer_id = :viewer AND author_id IN (:ids)"""
				.formatted(RankingSignalJdbcStore.AFFINITY_DECAY), ids(viewerId, authorIds),
				rs -> {
					result.put(rs.getObject("author_id", UUID.class), new AffinityRow(rs.getDouble("score"),
							rs.getDouble("negative"), rs.getInt("impressions_no_engage")));
				});
		return result;
	}

	@Override
	public Map<UUID, Double> reciprocity(UUID viewerId, Collection<UUID> authorIds) {
		Map<UUID, Double> result = new HashMap<>();
		if (authorIds.isEmpty()) {
			return result;
		}
		jdbc.query("""
				SELECT viewer_id, score * %s AS score FROM user_author_affinity
				WHERE author_id = :viewer AND viewer_id IN (:ids)""".formatted(RankingSignalJdbcStore.AFFINITY_DECAY),
				ids(viewerId, authorIds), rs -> {
					result.put(rs.getObject("viewer_id", UUID.class), rs.getDouble("score"));
				});
		return result;
	}

	@Override
	public Map<UUID, Long> mutualFriends(UUID viewerId, Collection<UUID> authorIds) {
		Map<UUID, Long> result = new HashMap<>();
		if (authorIds.isEmpty()) {
			return result;
		}
		jdbc.query("""
				SELECT b.followee_id AS author_id, count(*) AS mutual
				FROM follower a JOIN follower b ON b.follower_id = a.followee_id
				WHERE a.follower_id = :viewer AND b.followee_id IN (:ids)
				GROUP BY b.followee_id""", ids(viewerId, authorIds), rs -> {
					result.put(rs.getObject("author_id", UUID.class), rs.getLong("mutual"));
				});
		return result;
	}

	@Override
	public List<EngagerRow> friendEngagers(UUID viewerId, Collection<UUID> postIds) {
		if (postIds.isEmpty()) {
			return List.of();
		}
		return jdbc.query("""
				SELECT pe.post_id, pe.user_id, pe.reacted, pe.comment_count, pe.last_at
				FROM post_engager pe JOIN follower fo ON fo.followee_id = pe.user_id AND fo.follower_id = :viewer
				WHERE pe.post_id IN (:ids)
				ORDER BY pe.comment_count > 0 DESC, pe.last_at DESC""", ids(viewerId, postIds),
				(rs, i) -> new EngagerRow(rs.getObject("post_id", UUID.class), rs.getObject("user_id", UUID.class),
						rs.getBoolean("reacted"), rs.getInt("comment_count"), rs.getTimestamp("last_at").toInstant()));
	}

	@Override
	public Map<String, FormatRow> formats(UUID viewerId) {
		Map<String, FormatRow> result = new HashMap<>();
		jdbc.query("SELECT format, impressions, engagements FROM user_format_affinity WHERE viewer_id = :viewer",
				new MapSqlParameterSource("viewer", viewerId), rs -> {
					result.put(rs.getString("format"), new FormatRow(rs.getLong("impressions"), rs.getLong("engagements")));
				});
		return result;
	}

	private static MapSqlParameterSource window(UUID viewerId, Duration window, int limit) {
		return new MapSqlParameterSource("viewer", viewerId)
				.addValue("since", Timestamp.from(Instant.now().minus(window))).addValue("limit", limit);
	}

	private static MapSqlParameterSource ids(UUID viewerId, Collection<UUID> ids) {
		return new MapSqlParameterSource("viewer", viewerId).addValue("ids", ids);
	}
}
