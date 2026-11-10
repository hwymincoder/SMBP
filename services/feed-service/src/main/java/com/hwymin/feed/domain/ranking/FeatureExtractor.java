package com.hwymin.feed.domain.ranking;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FeatureExtractor {

	static final double RECENCY_HALF_LIFE_HOURS = 24;

	private FeatureExtractor() {
	}

	public static double[] extract(CandidateSignals c, Instant now) {
		double[] x = new double[Feature.COUNT];
		CandidateSignals.Relationship r = c.relationship();
		set(x, Feature.AFFINITY, saturate(r.affinity(), 5));
		set(x, Feature.RECIPROCITY, saturate(r.reciprocity(), 5));
		set(x, Feature.FRIEND, r.friend() ? 1 : 0);
		set(x, Feature.MUTUAL_FRIENDS, saturate(r.mutualFriends(), 5));
		set(x, Feature.SELF, c.source() == Source.SELF ? 1 : 0);
		set(x, Feature.RECENCY, recency(c.postCreatedAt(), now));
		set(x, Feature.REACTIONS, logScale(c.reactions(), 100));
		set(x, Feature.COMMENTS, logScale(c.comments(), 50));
		set(x, Feature.VELOCITY, saturate(c.velocity(), 10));
		set(x, Feature.FRIENDS_ENGAGED, saturate(c.friendsEngaged(), 3));
		set(x, Feature.HAS_MEDIA, c.format() == PostFormat.TEXT ? 0 : 1);
		set(x, Feature.CONTENT_LENGTH, logScale(c.contentLength(), 1000));
		set(x, Feature.FORMAT_AFFINITY, clamp(c.formatEngageRate()));
		set(x, Feature.NEGATIVE, saturate(r.negative(), 1));
		set(x, Feature.FATIGUE, saturate(r.impressionsNoEngage(), 10));
		set(x, Feature.HIDE_RATE, clamp((c.hides() + 2.0 * c.reports()) / (c.impressions() + 20.0)));
		set(x, Feature.SEEN, c.seenBefore() ? 1 : 0);
		set(x, Feature.BUMPED, c.bumped() ? 1 : 0);
		set(x, Feature.BAIT, c.bait() ? 1 : 0);
		set(x, Feature.BACKFILL_PRIOR, clamp(c.backfillPrior()));
		set(x, Feature.SUGGESTED, c.source() == Source.SUGGESTED ? 1 : 0);
		return x;
	}

	public static Map<String, Double> toMap(double[] x) {
		Map<String, Double> map = new LinkedHashMap<>();
		for (Feature feature : Feature.values()) {
			map.put(feature.name(), round(x[feature.ordinal()]));
		}
		return map;
	}

	public static double[] fromMap(Map<String, ? extends Number> map) {
		double[] x = new double[Feature.COUNT];
		for (Feature feature : Feature.values()) {
			Number value = map.get(feature.name());
			x[feature.ordinal()] = value == null ? 0 : value.doubleValue();
		}
		return x;
	}

	public static EnumMap<Feature, Double> named(double[] x) {
		EnumMap<Feature, Double> map = new EnumMap<>(Feature.class);
		for (Feature feature : Feature.values()) {
			map.put(feature, x[feature.ordinal()]);
		}
		return map;
	}

	static double recency(Instant createdAt, Instant now) {
		double hours = Math.max(0, Duration.between(createdAt, now).toSeconds() / 3600.0);
		return Math.pow(0.5, hours / RECENCY_HALF_LIFE_HOURS);
	}

	static double saturate(double value, double k) {
		double v = Math.max(0, value);
		return v / (v + k);
	}

	static double logScale(double value, double max) {
		return clamp(Math.log1p(Math.max(0, value)) / Math.log1p(max));
	}

	static double clamp(double value) {
		return Math.max(0, Math.min(1, value));
	}

	private static void set(double[] x, Feature feature, double value) {
		x[feature.ordinal()] = value;
	}

	private static double round(double value) {
		return Math.round(value * 1_000_000d) / 1_000_000d;
	}
}
