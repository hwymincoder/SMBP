package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.ranking.Reason;
import com.hwymin.feed.domain.repository.ImpressionStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
class ImpressionJdbcStore implements ImpressionStore {

	private static final TypeReference<Map<String, Double>> FEATURES = new TypeReference<>() {
	};
	private static final TypeReference<List<Reason>> REASONS = new TypeReference<>() {
	};

	private static final String SERVE = """
			INSERT INTO feed_impression (viewer_id, post_id, author_id, format, session_id, position, source, served_at,
			    features, reasons, model_version, score)
			VALUES (?, ?, ?, ?, ?, ?, ?, now(), ?::jsonb, ?::jsonb, ?, ?)
			ON CONFLICT (viewer_id, post_id) DO UPDATE SET
			    author_id = EXCLUDED.author_id, format = EXCLUDED.format, session_id = EXCLUDED.session_id,
			    position = EXCLUDED.position, source = EXCLUDED.source, served_at = now(), features = EXCLUDED.features,
			    reasons = EXCLUDED.reasons, model_version = EXCLUDED.model_version, score = EXCLUDED.score""";

	private static final String RECORD_COLUMNS = """
			post_id, author_id, source, features::text AS features, reasons::text AS reasons, model_version, score,
			served_at, seen_at, dwell_ms""";

	private final JdbcTemplate jdbc;
	private final NamedParameterJdbcTemplate named;
	private final ObjectMapper mapper;

	ImpressionJdbcStore(JdbcTemplate jdbc, NamedParameterJdbcTemplate named, ObjectMapper mapper) {
		this.jdbc = jdbc;
		this.named = named;
		this.mapper = mapper;
	}

	@Override
	public void logServed(UUID viewerId, UUID sessionId, List<Served> served) {
		if (served.isEmpty()) {
			return;
		}
		List<Object[]> batch = new ArrayList<>(served.size());
		for (Served s : served) {
			batch.add(new Object[] { viewerId, s.postId(), s.authorId(), s.format(), sessionId, s.position(), s.source(),
					mapper.writeValueAsString(s.features()), mapper.writeValueAsString(s.reasons()), s.modelVersion(),
					s.score() });
		}
		jdbc.batchUpdate(SERVE, batch);
	}

	@Override
	public Set<UUID> servedInSession(UUID viewerId, UUID sessionId) {
		return new HashSet<>(jdbc.queryForList(
				"SELECT post_id FROM feed_impression WHERE viewer_id = ? AND session_id = ?", UUID.class, viewerId,
				sessionId));
	}

	@Override
	public Optional<Target> markSeen(UUID viewerId, UUID postId) {
		return jdbc.query("""
				UPDATE feed_impression SET seen_at = now() WHERE viewer_id = ? AND post_id = ? AND seen_at IS NULL
				RETURNING author_id, format""", ImpressionJdbcStore::target, viewerId, postId).stream().findFirst();
	}

	@Override
	public Optional<Dwell> addDwell(UUID viewerId, UUID postId, long dwellMs) {
		return jdbc.query("""
				UPDATE feed_impression SET dwell_ms = dwell_ms + ? WHERE viewer_id = ? AND post_id = ?
				RETURNING author_id, format, dwell_ms - ? AS before, dwell_ms AS after""",
				(rs, i) -> new Dwell(rs.getObject("author_id", UUID.class), rs.getString("format"), rs.getLong("before"),
						rs.getLong("after")),
				dwellMs, viewerId, postId, dwellMs).stream().findFirst();
	}

	@Override
	public Optional<Target> markClicked(UUID viewerId, UUID postId) {
		return jdbc.query("""
				UPDATE feed_impression SET clicked_at = now() WHERE viewer_id = ? AND post_id = ?
				RETURNING author_id, format""", ImpressionJdbcStore::target, viewerId, postId).stream().findFirst();
	}

	@Override
	public Optional<ServedRecord> find(UUID viewerId, UUID postId) {
		return jdbc.query("SELECT " + RECORD_COLUMNS + " FROM feed_impression WHERE viewer_id = ? AND post_id = ?",
				this::record, viewerId, postId).stream().findFirst();
	}

	@Override
	public Map<UUID, ServedRecord> find(UUID viewerId, Collection<UUID> postIds) {
		Map<UUID, ServedRecord> result = new HashMap<>();
		if (postIds.isEmpty()) {
			return result;
		}
		named.query("SELECT " + RECORD_COLUMNS + " FROM feed_impression WHERE viewer_id = :viewer AND post_id IN (:ids)",
				new MapSqlParameterSource("viewer", viewerId).addValue("ids", postIds), (RowMapper<ServedRecord>) this::record)
				.forEach(r -> result.put(r.postId(), r));
		return result;
	}

	@Override
	public List<TrainingRow> trainingSamples(Instant since, int limit) {
		return jdbc.query("""
				SELECT features::text AS features, reacted_at IS NOT NULL AS reacted, commented_at IS NOT NULL AS commented,
				       dwell_ms, hidden_at IS NOT NULL AS hidden
				FROM feed_impression
				WHERE (seen_at IS NOT NULL OR hidden_at IS NOT NULL) AND served_at >= ?
				ORDER BY served_at DESC LIMIT ?""",
				(rs, i) -> new TrainingRow(mapper.readValue(rs.getString("features"), FEATURES),
						rs.getBoolean("reacted"), rs.getBoolean("commented"), rs.getLong("dwell_ms"),
						rs.getBoolean("hidden")),
				Timestamp.from(since), limit);
	}

	private ServedRecord record(ResultSet rs, int row) throws SQLException {
		Timestamp seen = rs.getTimestamp("seen_at");
		return new ServedRecord(rs.getObject("post_id", UUID.class), rs.getObject("author_id", UUID.class),
				rs.getString("source"), mapper.readValue(rs.getString("features"), FEATURES),
				mapper.readValue(rs.getString("reasons"), REASONS), rs.getString("model_version"), rs.getDouble("score"),
				rs.getTimestamp("served_at").toInstant(), seen == null ? null : seen.toInstant(), rs.getLong("dwell_ms"));
	}

	private static Target target(ResultSet rs, int row) throws SQLException {
		return new Target(rs.getObject("author_id", UUID.class), rs.getString("format"));
	}
}
