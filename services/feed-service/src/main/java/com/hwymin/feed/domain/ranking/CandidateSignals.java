package com.hwymin.feed.domain.ranking;

import java.time.Instant;
import java.util.UUID;

public record CandidateSignals(UUID postId, UUID authorId, Source source, Instant postCreatedAt, PostFormat format,
		int contentLength, boolean bait, long reactions, long comments, double velocity, long impressions, long hides,
		long reports, Relationship relationship, double formatEngageRate, boolean seenBefore, boolean bumped,
		double backfillPrior, SocialContext socialContext) {

	public record Relationship(boolean friend, double affinity, double reciprocity, double negative,
			int impressionsNoEngage, long mutualFriends) {

		public static final Relationship NONE = new Relationship(false, 0, 0, 0, 0, 0);
	}

	public long friendsEngaged() {
		return socialContext == null ? 0 : socialContext.total();
	}
}
