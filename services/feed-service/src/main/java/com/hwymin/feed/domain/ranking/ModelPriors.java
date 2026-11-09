package com.hwymin.feed.domain.ranking;

import java.util.EnumMap;
import java.util.Map;

import static com.hwymin.feed.domain.ranking.Feature.AFFINITY;
import static com.hwymin.feed.domain.ranking.Feature.BACKFILL_PRIOR;
import static com.hwymin.feed.domain.ranking.Feature.BAIT;
import static com.hwymin.feed.domain.ranking.Feature.BUMPED;
import static com.hwymin.feed.domain.ranking.Feature.COMMENTS;
import static com.hwymin.feed.domain.ranking.Feature.CONTENT_LENGTH;
import static com.hwymin.feed.domain.ranking.Feature.FATIGUE;
import static com.hwymin.feed.domain.ranking.Feature.FORMAT_AFFINITY;
import static com.hwymin.feed.domain.ranking.Feature.FRIEND;
import static com.hwymin.feed.domain.ranking.Feature.FRIENDS_ENGAGED;
import static com.hwymin.feed.domain.ranking.Feature.HAS_MEDIA;
import static com.hwymin.feed.domain.ranking.Feature.HIDE_RATE;
import static com.hwymin.feed.domain.ranking.Feature.MUTUAL_FRIENDS;
import static com.hwymin.feed.domain.ranking.Feature.NEGATIVE;
import static com.hwymin.feed.domain.ranking.Feature.REACTIONS;
import static com.hwymin.feed.domain.ranking.Feature.RECENCY;
import static com.hwymin.feed.domain.ranking.Feature.RECIPROCITY;
import static com.hwymin.feed.domain.ranking.Feature.SEEN;
import static com.hwymin.feed.domain.ranking.Feature.SELF;
import static com.hwymin.feed.domain.ranking.Feature.SUGGESTED;
import static com.hwymin.feed.domain.ranking.Feature.VELOCITY;

public final class ModelPriors {

	private static final Map<Head, HeadModel> PRIORS = new EnumMap<>(Head.class);

	static {
		PRIORS.put(Head.REACT, head(-3.0, Map.ofEntries(
				Map.entry(AFFINITY, 2.5), Map.entry(RECIPROCITY, 0.8), Map.entry(FRIEND, 0.6),
				Map.entry(MUTUAL_FRIENDS, 0.3), Map.entry(SELF, -2.0), Map.entry(RECENCY, 1.2),
				Map.entry(REACTIONS, 1.0), Map.entry(COMMENTS, 0.4), Map.entry(VELOCITY, 0.8),
				Map.entry(FRIENDS_ENGAGED, 1.0), Map.entry(HAS_MEDIA, 0.4), Map.entry(CONTENT_LENGTH, 0.1),
				Map.entry(FORMAT_AFFINITY, 1.0), Map.entry(NEGATIVE, -2.0), Map.entry(FATIGUE, -1.0),
				Map.entry(HIDE_RATE, -1.5), Map.entry(SEEN, -1.0), Map.entry(BUMPED, 0.2), Map.entry(BAIT, 0.3),
				Map.entry(BACKFILL_PRIOR, 0.8), Map.entry(SUGGESTED, -0.5))));
		PRIORS.put(Head.COMMENT, head(-4.2, Map.ofEntries(
				Map.entry(AFFINITY, 2.8), Map.entry(RECIPROCITY, 1.2), Map.entry(FRIEND, 0.8),
				Map.entry(MUTUAL_FRIENDS, 0.3), Map.entry(SELF, -1.0), Map.entry(RECENCY, 1.0),
				Map.entry(REACTIONS, 0.3), Map.entry(COMMENTS, 1.5), Map.entry(VELOCITY, 0.8),
				Map.entry(FRIENDS_ENGAGED, 1.2), Map.entry(HAS_MEDIA, 0.1), Map.entry(CONTENT_LENGTH, 0.5),
				Map.entry(FORMAT_AFFINITY, 0.6), Map.entry(NEGATIVE, -2.0), Map.entry(FATIGUE, -1.0),
				Map.entry(HIDE_RATE, -1.5), Map.entry(SEEN, -0.6), Map.entry(BUMPED, 0.6), Map.entry(BAIT, 0.5),
				Map.entry(BACKFILL_PRIOR, 0.5), Map.entry(SUGGESTED, -0.8))));
		PRIORS.put(Head.DWELL, head(-1.5, Map.ofEntries(
				Map.entry(AFFINITY, 1.2), Map.entry(RECIPROCITY, 0.3), Map.entry(FRIEND, 0.3),
				Map.entry(MUTUAL_FRIENDS, 0.2), Map.entry(SELF, -0.5), Map.entry(RECENCY, 0.5),
				Map.entry(REACTIONS, 0.5), Map.entry(COMMENTS, 0.6), Map.entry(VELOCITY, 0.3),
				Map.entry(FRIENDS_ENGAGED, 0.4), Map.entry(HAS_MEDIA, 0.8), Map.entry(CONTENT_LENGTH, 1.0),
				Map.entry(FORMAT_AFFINITY, 1.2), Map.entry(NEGATIVE, -1.0), Map.entry(FATIGUE, -0.8),
				Map.entry(HIDE_RATE, -0.8), Map.entry(SEEN, -1.2), Map.entry(BUMPED, 0.2), Map.entry(BAIT, -0.3),
				Map.entry(BACKFILL_PRIOR, 0.3), Map.entry(SUGGESTED, -0.2))));
		PRIORS.put(Head.HIDE, head(-5.0, Map.ofEntries(
				Map.entry(AFFINITY, -2.0), Map.entry(RECIPROCITY, -0.5), Map.entry(FRIEND, -0.8),
				Map.entry(MUTUAL_FRIENDS, -0.3), Map.entry(SELF, -5.0), Map.entry(REACTIONS, -0.2),
				Map.entry(COMMENTS, -0.2), Map.entry(FRIENDS_ENGAGED, -0.5), Map.entry(FORMAT_AFFINITY, -0.5),
				Map.entry(NEGATIVE, 3.0), Map.entry(FATIGUE, 1.0), Map.entry(HIDE_RATE, 3.0), Map.entry(SEEN, 0.3),
				Map.entry(BAIT, 1.5), Map.entry(SUGGESTED, 0.8))));
	}

	private ModelPriors() {
	}

	public static HeadModel of(Head head) {
		return PRIORS.get(head);
	}

	private static HeadModel head(double bias, Map<Feature, Double> weights) {
		double[] w = new double[Feature.COUNT];
		weights.forEach((feature, value) -> w[feature.ordinal()] = value);
		return new HeadModel(bias, w, 0);
	}
}
