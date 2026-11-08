package com.hwymin.feed.domain.ranking;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class RankingPolicyTest {

	private final Instant now = Instant.parse("2026-10-01T00:00:00Z");

	@Test
	void reproducesTheWorkedExampleOfTheReport() {
		double affinity = RankingPolicy.affinity(4, 2, 3);
		assertThat(affinity).isCloseTo(0.615, within(0.001));
		assertThat(RankingPolicy.postLimit(affinity)).isEqualTo(14);

		double p1 = RankingPolicy.score(affinity, RankingPolicy.engagement(12, 4),
				RankingPolicy.recency(Duration.ofHours(24)));
		double p2 = RankingPolicy.score(affinity, RankingPolicy.engagement(0, 0),
				RankingPolicy.recency(Duration.ofHours(144)));
		assertThat(p1).isCloseTo(0.533, within(0.001));
		assertThat(p2).isCloseTo(0.127, within(0.001));
	}

	@Test
	void postLimitGoesFromFiveForStrangersToTwentyForClosestFriends() {
		assertThat(RankingPolicy.postLimit(0)).isEqualTo(5);
		assertThat(RankingPolicy.postLimit(1)).isEqualTo(20);
	}

	@Test
	void selectKeepsTheBestPostsUpToTheLimit() {
		List<RankingPolicy.Candidate> candidates = new ArrayList<>();
		for (int i = 0; i < 30; i++) {
			candidates.add(new RankingPolicy.Candidate(UUID.randomUUID(), now.minus(Duration.ofHours(i)), i, 0));
		}
		List<RankingPolicy.Ranked> selected = RankingPolicy.select(candidates, 0, now);
		assertThat(selected).hasSize(5);
		assertThat(selected).isSortedAccordingTo((a, b) -> Double.compare(b.score(), a.score()));
	}

	@Test
	void veryOldPostsAreDroppedButAtLeastThreeRemain() {
		List<RankingPolicy.Candidate> candidates = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			candidates.add(new RankingPolicy.Candidate(UUID.randomUUID(), now.minus(Duration.ofDays(30)), 0, 0));
		}
		assertThat(RankingPolicy.select(candidates, 0, now)).hasSize(3);
	}

	@Test
	void freshPostOutranksAMuchOlderOneWithTheSameScore() {
		assertThat(RankingPolicy.rankKey(now, 0.2)).isGreaterThan(RankingPolicy.rankKey(now.minus(Duration.ofDays(5)), 0.2));
	}

	@Test
	void missingSignalsFallBackToNewestFirst() {
		UUID newest = UUID.randomUUID();
		List<RankingPolicy.Candidate> candidates = List.of(
				new RankingPolicy.Candidate(UUID.randomUUID(), now.minus(Duration.ofHours(48)), 0, 0),
				new RankingPolicy.Candidate(newest, now.minus(Duration.ofHours(1)), 0, 0));
		assertThat(RankingPolicy.select(candidates, 0, now).getFirst().postId()).isEqualTo(newest);
	}
}
