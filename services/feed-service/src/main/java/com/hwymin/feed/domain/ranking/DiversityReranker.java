package com.hwymin.feed.domain.ranking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class DiversityReranker {

	static final double SAME_AUTHOR_PENALTY = 0.6;
	static final int AUTHOR_WINDOW = 3;
	static final double SAME_FORMAT_PENALTY = 0.85;
	static final int SUGGESTED_WINDOW = 4;
	static final double SUGGESTED_HOLD_BACK = 0.01;
	static final double GOOD_CONNECTED_SCORE = 0.05;
	static final double EXPLORATION_RATE = 0.05;
	static final int SEARCH_WINDOW = 40;

	private DiversityReranker() {
	}

	public static List<RankedPost> rerank(List<RankedPost> posts, int limit, long seed) {
		Random random = new Random(seed);
		List<RankedPost> fresh = new ArrayList<>();
		List<RankedPost> seen = new ArrayList<>();
		for (RankedPost post : posts) {
			(post.inSeenTier() ? seen : fresh).add(post);
		}
		List<RankedPost> out = new ArrayList<>(Math.min(limit, posts.size()));
		pick(fresh, out, limit, random);
		pick(seen, out, limit, random);
		return out;
	}

	private static void pick(List<RankedPost> tier, List<RankedPost> out, int limit, Random random) {
		List<RankedPost> pool = new ArrayList<>(tier);
		pool.sort(Comparator.comparingDouble(RankedPost::score).reversed());
		while (!pool.isEmpty() && out.size() < limit) {
			if (pool.size() > 4 && random.nextDouble() < EXPLORATION_RATE) {
				int from = pool.size() / 2;
				out.add(pool.remove(from + random.nextInt(pool.size() - from)).explore());
				continue;
			}
			boolean connectedLeft = pool.stream()
					.anyMatch(p -> p.signals().source() != Source.SUGGESTED && p.score() >= GOOD_CONNECTED_SCORE);
			int best = 0;
			double bestScore = Double.NEGATIVE_INFINITY;
			for (int i = 0; i < Math.min(SEARCH_WINDOW, pool.size()); i++) {
				double adjusted = adjusted(pool.get(i), out, connectedLeft);
				if (adjusted > bestScore) {
					bestScore = adjusted;
					best = i;
				}
			}
			out.add(pool.remove(best));
		}
	}

	static double adjusted(RankedPost candidate, List<RankedPost> out, boolean connectedLeft) {
		CandidateSignals c = candidate.signals();
		double factor = 1;
		int sameAuthor = 0;
		for (int i = Math.max(0, out.size() - AUTHOR_WINDOW); i < out.size(); i++) {
			if (out.get(i).signals().authorId().equals(c.authorId())) {
				sameAuthor++;
			}
		}
		factor *= Math.pow(SAME_AUTHOR_PENALTY, sameAuthor);
		if (out.size() >= 2 && out.get(out.size() - 1).signals().format() == c.format()
				&& out.get(out.size() - 2).signals().format() == c.format()) {
			factor *= SAME_FORMAT_PENALTY;
		}
		if (c.source() == Source.SUGGESTED && connectedLeft) {
			for (int i = Math.max(0, out.size() - SUGGESTED_WINDOW); i < out.size(); i++) {
				if (out.get(i).signals().source() == Source.SUGGESTED) {
					factor *= SUGGESTED_HOLD_BACK;
					break;
				}
			}
		}
		return ValueModel.scale(candidate.score(), factor);
	}
}
