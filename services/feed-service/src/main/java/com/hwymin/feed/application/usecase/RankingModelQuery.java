package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.ranking.FeatureExtractor;
import com.hwymin.feed.domain.ranking.Head;
import com.hwymin.feed.domain.ranking.HeadModel;
import com.hwymin.feed.domain.ranking.PredictionModel;
import com.hwymin.feed.domain.ranking.ValueModel;
import com.hwymin.feed.domain.repository.RankingModelStore;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RankingModelQuery {

	public record ActiveHead(int version, boolean learned, double bias, Map<String, Double> weights) {
	}

	public record Overview(String version, Map<String, Double> valueWeights, Map<String, ActiveHead> heads,
			List<RankingModelStore.ModelRecord> history) {
	}

	private final RankingModelProvider provider;
	private final RankingModelStore store;

	public RankingModelQuery(RankingModelProvider provider, RankingModelStore store) {
		this.provider = provider;
		this.store = store;
	}

	public Overview overview(int historyLimit) {
		provider.refresh();
		PredictionModel model = provider.current();
		Map<String, ActiveHead> heads = new LinkedHashMap<>();
		for (Head head : Head.values()) {
			HeadModel h = model.head(head);
			heads.put(head.name(),
					new ActiveHead(h.version(), h.version() > 0, h.bias(), FeatureExtractor.toMap(h.weights())));
		}
		Map<String, Double> value = new LinkedHashMap<>();
		for (Head head : Head.values()) {
			value.put(head.name(), ValueModel.WEIGHTS.get(head));
		}
		return new Overview(model.version(), value, heads, store.history(historyLimit));
	}
}
