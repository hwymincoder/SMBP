package com.hwymin.feed.domain.ranking;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

final class Candidates {

	static final Instant NOW = Instant.parse("2026-11-09T12:00:00Z");

	private Candidates() {
	}

	static Builder friendPost() {
		return new Builder();
	}

	static final class Builder {

		UUID postId = UUID.randomUUID();
		UUID authorId = UUID.randomUUID();
		Source source = Source.FRIEND;
		Duration age = Duration.ofHours(2);
		PostFormat format = PostFormat.TEXT;
		int contentLength = 80;
		boolean bait;
		long reactions;
		long comments;
		double velocity;
		long impressions;
		long hides;
		long reports;
		double affinity;
		double negative;
		long mutual;
		boolean seen;
		boolean bumped;
		SocialContext social;

		Builder author(UUID id) {
			authorId = id;
			return this;
		}

		Builder source(Source value) {
			source = value;
			return this;
		}

		Builder age(Duration value) {
			age = value;
			return this;
		}

		Builder format(PostFormat value) {
			format = value;
			return this;
		}

		Builder bait() {
			bait = true;
			return this;
		}

		Builder engagement(long r, long c) {
			reactions = r;
			comments = c;
			return this;
		}

		Builder velocity(double value) {
			velocity = value;
			return this;
		}

		Builder hides(long impressionCount, long hideCount) {
			impressions = impressionCount;
			hides = hideCount;
			return this;
		}

		Builder affinity(double value) {
			affinity = value;
			return this;
		}

		Builder negative(double value) {
			negative = value;
			return this;
		}

		Builder seen() {
			seen = true;
			return this;
		}

		Builder bumped() {
			seen = true;
			bumped = true;
			return this;
		}

		Builder friendsEngaged(long count) {
			social = new SocialContext(SocialContext.FRIENDS_COMMENTED, List.of(UUID.randomUUID()), count);
			return this;
		}

		CandidateSignals build() {
			CandidateSignals.Relationship relationship = source == Source.SELF ? CandidateSignals.Relationship.NONE
					: new CandidateSignals.Relationship(source == Source.FRIEND, affinity, 0, negative, 0, mutual);
			return new CandidateSignals(postId, authorId, source, NOW.minus(age), format, contentLength, bait, reactions,
					comments, velocity, impressions, hides, reports, relationship, 0.25, seen, bumped,
					RankingPolicy.REALTIME_SCORE, social);
		}

		RankedPost ranked() {
			return FeedRanker.score(build(), PredictionModel.priors(), NOW);
		}
	}
}
