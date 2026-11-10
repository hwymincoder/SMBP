package com.hwymin.feed.domain.ranking;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ValueModel {

	public static final Map<Head, Double> WEIGHTS = Map.of(Head.REACT, 1.0, Head.COMMENT, 4.0, Head.DWELL, 0.5,
			Head.HIDE, -6.0);

	static final double BAIT_DEMOTION = 0.6;
	static final double MAX_HIDE_DEMOTION = 0.8;
	static final double SEEN_DEMOTION = 0.15;
	static final Duration FRESH_OWN_POST = Duration.ofHours(6);
	public static final double OWN_POST_PIN = 10;

	public record Impact(Feature feature, double value, double impact) {
	}

	private ValueModel() {
	}

	public static double value(Map<Head, Double> p) {
		double v = 0;
		for (Map.Entry<Head, Double> entry : p.entrySet()) {
			v += WEIGHTS.get(entry.getKey()) * entry.getValue();
		}
		return v;
	}

	public static double integrity(double[] x) {
		double m = x[Feature.BAIT.ordinal()] > 0 ? BAIT_DEMOTION : 1;
		return m * (1 - Math.min(MAX_HIDE_DEMOTION, 5 * x[Feature.HIDE_RATE.ordinal()]));
	}

	public static double score(CandidateSignals c, double[] x, Map<Head, Double> p, Instant now) {
		if (c.source() == Source.SELF && Duration.between(c.postCreatedAt(), now).compareTo(FRESH_OWN_POST) < 0) {
			return OWN_POST_PIN + x[Feature.RECENCY.ordinal()];
		}
		double factor = integrity(x);
		if (c.seenBefore() && !c.bumped()) {
			factor *= SEEN_DEMOTION;
		}
		return scale(value(p), factor);
	}

	public static double scale(double score, double factor) {
		return score >= 0 ? score * factor : score / Math.max(factor, 1e-6);
	}

	public static List<Impact> impacts(PredictionModel model, double[] x) {
		EnumMap<Head, Double> p = model.predict(x);
		List<Impact> impacts = new ArrayList<>(Feature.COUNT);
		for (Feature feature : Feature.values()) {
			double gradient = 0;
			for (Head head : Head.values()) {
				double ph = p.get(head);
				gradient += WEIGHTS.get(head) * ph * (1 - ph) * model.head(head).weight(feature);
			}
			double xi = x[feature.ordinal()];
			impacts.add(new Impact(feature, xi, xi * gradient));
		}
		impacts.sort(Comparator.comparingDouble((Impact i) -> Math.abs(i.impact())).reversed());
		return impacts;
	}
}
