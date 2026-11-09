package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.exception.NotServedException;
import com.hwymin.feed.domain.ranking.FeatureExtractor;
import com.hwymin.feed.domain.ranking.Head;
import com.hwymin.feed.domain.ranking.PredictionModel;
import com.hwymin.feed.domain.ranking.Reason;
import com.hwymin.feed.domain.ranking.ValueModel;
import com.hwymin.feed.domain.repository.ImpressionStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ExplainPostUseCase {

	static final int TOP_FACTORS = 6;
	static final double MIN_IMPACT = 1e-4;

	public record Factor(String feature, double value, double impact) {
	}

	public record Explanation(UUID postId, String source, List<Reason> reasons, Map<String, Double> probabilities,
			double value, double score, List<Factor> factors, String modelVersion, Instant servedAt) {
	}

	private final ImpressionStore impressions;
	private final RankingModelProvider models;

	public ExplainPostUseCase(ImpressionStore impressions, RankingModelProvider models) {
		this.impressions = impressions;
		this.models = models;
	}

	public Explanation explain(UUID viewerId, UUID postId) {
		ImpressionStore.ServedRecord record = impressions.find(viewerId, postId).orElseThrow(NotServedException::new);
		double[] x = FeatureExtractor.fromMap(record.features());
		PredictionModel model = models.current();
		EnumMap<Head, Double> p = model.predict(x);
		Map<String, Double> probabilities = new LinkedHashMap<>();
		p.forEach((head, value) -> probabilities.put(head.name(), value));
		List<Factor> factors = ValueModel.impacts(model, x).stream().filter(i -> Math.abs(i.impact()) >= MIN_IMPACT)
				.limit(TOP_FACTORS).map(i -> new Factor(i.feature().name(), i.value(), i.impact())).toList();
		return new Explanation(postId, record.source(), record.reasons(), probabilities, ValueModel.value(p),
				record.score(), factors, record.modelVersion(), record.servedAt());
	}
}
