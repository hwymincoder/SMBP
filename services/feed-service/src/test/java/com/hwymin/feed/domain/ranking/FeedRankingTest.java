package com.hwymin.feed.domain.ranking;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.hwymin.feed.domain.ranking.Candidates.NOW;
import static com.hwymin.feed.domain.ranking.Candidates.friendPost;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

class FeedRankingTest {

	@Test
	void everyFeatureIsNormalisedBetweenZeroAndOne() {
		CandidateSignals extreme = friendPost().engagement(10_000, 5_000).velocity(1e6).affinity(1e6).negative(1e6)
				.hides(1, 1_000).bait().bumped().friendsEngaged(500).format(PostFormat.ALBUM).build();
		for (double value : FeatureExtractor.extract(extreme, NOW)) {
			assertThat(value).isBetween(0.0, 1.0);
		}
		double[] x = FeatureExtractor.extract(extreme, NOW);
		assertThat(FeatureExtractor.fromMap(FeatureExtractor.toMap(x))).containsExactly(x,
				offset(1e-6));
	}

	@Test
	void closeFriendsOutrankStrangersAndOldPostsDecay() {
		double close = friendPost().affinity(20).ranked().score();
		double distant = friendPost().ranked().score();
		double old = friendPost().affinity(20).age(Duration.ofDays(6)).ranked().score();
		assertThat(close).isGreaterThan(distant);
		assertThat(close).isGreaterThan(old);
	}

	@Test
	void commentsWeighMoreThanReactions() {
		double withComments = friendPost().engagement(0, 10).ranked().score();
		double withReactions = friendPost().engagement(10, 0).ranked().score();
		assertThat(withComments).isGreaterThan(withReactions);
	}

	@Test
	void integrityDemotesBaitAndOftenHiddenPosts() {
		double clean = friendPost().engagement(20, 5).ranked().score();
		assertThat(friendPost().engagement(20, 5).bait().ranked().score()).isLessThan(clean);
		assertThat(friendPost().engagement(20, 5).hides(40, 10).ranked().score()).isLessThan(clean);
		assertThat(friendPost().negative(5).ranked().score()).isLessThan(friendPost().ranked().score());
	}

	@Test
	void ownFreshPostIsPinnedAboveEverything() {
		RankedPost own = friendPost().source(Source.SELF).age(Duration.ofMinutes(5)).ranked();
		RankedPost best = friendPost().affinity(100).engagement(500, 200).ranked();
		assertThat(own.score()).isGreaterThan(best.score());
		assertThat(own.reasons()).extracting(Reason::code).contains(Reason.OWN_POST);
	}

	@Test
	void seenPostsComeAfterFreshOnesUnlessBumped() {
		List<RankedPost> posts = List.of(friendPost().affinity(50).seen().ranked(), friendPost().ranked(),
				friendPost().bumped().ranked());
		List<RankedPost> ranked = DiversityReranker.rerank(posts, 10, 1);
		assertThat(ranked.getLast().signals().seenBefore()).isTrue();
		assertThat(ranked.getLast().signals().bumped()).isFalse();
		assertThat(posts.get(2).reasons()).extracting(Reason::code).contains(Reason.NEW_ACTIVITY);
	}

	@Test
	void ownFreshPostStaysOnTopEvenAfterItWasSeen() {
		RankedPost own = friendPost().source(Source.SELF).age(Duration.ofMinutes(10)).seen().ranked();
		List<RankedPost> ranked = DiversityReranker.rerank(List.of(friendPost().ranked(),
				friendPost().source(Source.SUGGESTED).engagement(100, 40).ranked(), own), 10, 2);
		assertThat(ranked.getFirst()).isSameAs(own);
		assertThat(own.inSeenTier()).isFalse();
		assertThat(friendPost().source(Source.SELF).age(Duration.ofDays(2)).seen().ranked().inSeenTier()).isTrue();
	}

	@Test
	void sameAuthorIsSpreadOut() {
		UUID chatty = UUID.randomUUID();
		List<RankedPost> posts = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			posts.add(friendPost().author(chatty).affinity(10).ranked());
		}
		posts.add(friendPost().affinity(6).ranked());
		posts.add(friendPost().affinity(6).ranked());
		List<RankedPost> ranked = DiversityReranker.rerank(posts, 10, 7);
		assertThat(ranked.subList(0, 3)).extracting(r -> r.signals().authorId())
				.as("no author fills the top three slots").doesNotHaveDuplicates();
	}

	@Test
	void suggestedPostsAreRationedWhileGoodFriendPostsRemain() {
		List<RankedPost> posts = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			posts.add(friendPost().source(Source.SUGGESTED).engagement(300, 100).velocity(50).ranked());
			posts.add(friendPost().affinity(2).ranked());
		}
		List<RankedPost> ranked = DiversityReranker.rerank(posts, 12, 3);
		for (int i = 0; i + 4 < 8; i++) {
			long suggested = ranked.subList(i, i + 4).stream()
					.filter(r -> r.signals().source() == Source.SUGGESTED && !r.explored()).count();
			assertThat(suggested).as("window starting at %d", i).isLessThanOrEqualTo(1);
		}
		assertThat(ranked).hasSize(12);
		assertThat(ranked.getFirst().reasons().getFirst().code()).isNotNull();
	}

	@Test
	void rerankingIsDeterministicForTheSameSeed() {
		List<RankedPost> posts = new ArrayList<>();
		for (int i = 0; i < 40; i++) {
			posts.add(friendPost().affinity(i % 7).engagement(i, i % 3).ranked());
		}
		assertThat(DiversityReranker.rerank(posts, 40, 99)).extracting(r -> r.signals().postId())
				.containsExactlyElementsOf(
						DiversityReranker.rerank(posts, 40, 99).stream().map(r -> r.signals().postId()).toList());
	}

	@Test
	void suggestedPostsExplainWhy() {
		RankedPost suggested = friendPost().source(Source.SUGGESTED).friendsEngaged(2).ranked();
		assertThat(suggested.reasons()).extracting(Reason::code).startsWith(Reason.SUGGESTED)
				.contains(Reason.FRIENDS_ENGAGED);
	}

	@Test
	void impactsExplainTheScore() {
		double[] x = FeatureExtractor.extract(friendPost().affinity(30).build(), NOW);
		List<ValueModel.Impact> impacts = ValueModel.impacts(PredictionModel.priors(), x);
		assertThat(impacts.getFirst().feature()).isEqualTo(Feature.AFFINITY);
		assertThat(impacts.getFirst().impact()).isPositive();
	}

	@Test
	void baitDetectionIgnoresDiacritics() {
		assertThat(EngagementBait.detect("Like nếu bạn đồng ý!")).isTrue();
		assertThat(EngagementBait.detect("Bình luận \"có\" để nhận quà")).isTrue();
		assertThat(EngagementBait.detect("Tag 3 người bạn thân nào")).isTrue();
		assertThat(EngagementBait.detect("Hôm nay trời đẹp, đi cà phê thôi")).isFalse();
		assertThat(EngagementBait.detect(null)).isFalse();
	}

	@Test
	void replayedEventsCountByWhenTheyHappened() {
		assertThat(Decay.weight(4, NOW.minus(Decay.VELOCITY_HALF_LIFE), NOW, Decay.VELOCITY_HALF_LIFE))
				.isCloseTo(2, offset(1e-9));
		assertThat(Decay.weight(4, NOW.plusSeconds(60), NOW, Decay.VELOCITY_HALF_LIFE)).isEqualTo(4);
		assertThat(Decay.weight(1, NOW.minus(Duration.ofDays(90)), NOW, Decay.AFFINITY_HALF_LIFE))
				.isCloseTo(0.125, offset(1e-9));
	}

	@Test
	void modelVersionNamesEveryHead() {
		assertThat(PredictionModel.priors().version()).isEqualTo("R0-C0-D0-H0");
	}
}
