package com.hwymin.feed.domain.ranking;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public final class RankingPolicy {

	public static final double REALTIME_SCORE = 0.2;
	static final double MIN_SCORE = 0.05;
	static final int MIN_POSTS = 3;
	private static final double HALF_LIFE_HOURS = 72;
	private static final double BOOST_SECONDS = 72 * 3600;

	public record Candidate(java.util.UUID postId, Instant createdAt, long reactions, long comments) {
	}

	public record Ranked(java.util.UUID postId, Instant createdAt, double score, double rankKey) {
	}

	private RankingPolicy() {
	}

	public static double affinity(long reactions, long comments, long mutualFriends) {
		double raw = reactions + 3.0 * comments + 2.0 * mutualFriends;
		return raw / (raw + 10);
	}

	public static double engagement(long reactions, long comments) {
		double value = reactions + 3.0 * comments;
		return value / (value + 20);
	}

	public static double recency(Duration age) {
		double hours = Math.max(0, age.toSeconds() / 3600.0);
		return Math.pow(0.5, hours / HALF_LIFE_HOURS);
	}

	public static double score(double affinity, double engagement, double recency) {
		return (0.5 * affinity + 0.3 * engagement + 0.2) * recency;
	}

	public static int postLimit(double affinity) {
		return 5 + (int) Math.round(15 * affinity);
	}

	public static double rankKey(Instant createdAt, double score) {
		return createdAt.getEpochSecond() + score * BOOST_SECONDS;
	}

	public static List<Ranked> select(List<Candidate> candidates, double affinity, Instant rankedAt) {
		List<Ranked> ranked = candidates.stream().map(c -> {
			double score = score(affinity, engagement(c.reactions(), c.comments()),
					recency(Duration.between(c.createdAt(), rankedAt)));
			return new Ranked(c.postId(), c.createdAt(), score, rankKey(c.createdAt(), score));
		}).sorted(Comparator.comparingDouble(Ranked::score).reversed()).toList();
		int limit = postLimit(affinity);
		long aboveFloor = ranked.stream().filter(r -> r.score() >= MIN_SCORE).count();
		int keep = (int) Math.min(limit, Math.max(aboveFloor, Math.min(MIN_POSTS, ranked.size())));
		return ranked.subList(0, Math.min(keep, ranked.size()));
	}
}
