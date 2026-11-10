package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.ranking.FeatureExtractor;
import com.hwymin.feed.domain.ranking.Head;
import com.hwymin.feed.domain.ranking.HeadModel;
import com.hwymin.feed.domain.repository.RankingModelStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Repository
class RankingModelJdbcStore implements RankingModelStore {

	private static final TypeReference<Map<String, Double>> WEIGHTS = new TypeReference<>() {
	};

	private final JdbcTemplate jdbc;
	private final ObjectMapper mapper;
	private final RowMapper<ModelRecord> rows;

	RankingModelJdbcStore(JdbcTemplate jdbc, ObjectMapper mapper) {
		this.jdbc = jdbc;
		this.mapper = mapper;
		this.rows = (rs, i) -> new ModelRecord(Head.valueOf(rs.getString("head")), rs.getInt("version"),
				rs.getDouble("bias"), mapper.readValue(rs.getString("weights"), WEIGHTS), rs.getInt("samples"),
				rs.getInt("positives"), rs.getDouble("logloss"), rs.getDouble("auc"),
				rs.getTimestamp("trained_at").toInstant(), rs.getBoolean("active"));
	}

	@Override
	public Map<Head, HeadModel> active() {
		Map<Head, HeadModel> result = new EnumMap<>(Head.class);
		jdbc.query(select("WHERE active"), rows).forEach(r -> result.put(r.head(),
				new HeadModel(r.bias(), FeatureExtractor.fromMap(r.weights()), r.version())));
		return result;
	}

	@Override
	public List<ModelRecord> history(int limit) {
		return jdbc.query(select("ORDER BY trained_at DESC, id DESC LIMIT ?"), rows, limit);
	}

	@Override
	public ModelRecord save(Head head, double bias, double[] weights, int samples, int positives, double logloss,
			double auc, boolean activate) {
		Integer version = jdbc.queryForObject("SELECT coalesce(max(version), 0) + 1 FROM ranking_model WHERE head = ?",
				Integer.class, head.name());
		if (activate) {
			jdbc.update("UPDATE ranking_model SET active = false WHERE head = ? AND active", head.name());
		}
		return jdbc.queryForObject("""
				INSERT INTO ranking_model (head, version, bias, weights, samples, positives, logloss, auc, active)
				VALUES (?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?)
				RETURNING head, version, bias, weights::text AS weights, samples, positives, logloss, auc, trained_at, active""",
				rows, head.name(), version, bias, mapper.writeValueAsString(FeatureExtractor.toMap(weights)), samples,
				positives, logloss, auc, activate);
	}

	private static String select(String tail) {
		return """
				SELECT head, version, bias, weights::text AS weights, samples, positives, logloss, auc, trained_at, active
				FROM ranking_model
				""" + tail;
	}
}
