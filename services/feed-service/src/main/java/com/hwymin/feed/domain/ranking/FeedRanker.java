package com.hwymin.feed.domain.ranking;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;

public final class FeedRanker {

	private FeedRanker() {
	}

	public static List<RankedPost> rank(List<CandidateSignals> candidates, PredictionModel model, Instant now,
			int limit, long seed) {
		List<RankedPost> scored = candidates.stream().map(c -> score(c, model, now)).toList();
		return DiversityReranker.rerank(scored, limit, seed);
	}

	public static RankedPost score(CandidateSignals c, PredictionModel model, Instant now) {
		double[] x = FeatureExtractor.extract(c, now);
		EnumMap<Head, Double> p = model.predict(x);
		return new RankedPost(c, x, p, ValueModel.score(c, x, p, now), Reasons.of(c, x), false);
	}
}
