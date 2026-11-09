package com.hwymin.feed.domain.repository;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CandidateStore {

	record PostRow(UUID postId, UUID authorId, String sourceType, Instant postCreatedAt, String format,
			int contentLength, boolean bait, long reactions, long comments, double velocity, long impressions,
			long hides, long reports, double backfillPrior, Instant seenAt) {
	}

	record AffinityRow(double score, double negative, int impressionsNoEngage) {
	}

	record EngagerRow(UUID postId, UUID userId, boolean reacted, int commentCount, Instant lastAt) {
	}

	record FormatRow(long impressions, long engagements) {
	}

	List<PostRow> connected(UUID viewerId, Duration window, int limit);

	List<PostRow> suggested(UUID viewerId, Duration window, int limit);

	Map<UUID, AffinityRow> affinities(UUID viewerId, Collection<UUID> authorIds);

	Map<UUID, Double> reciprocity(UUID viewerId, Collection<UUID> authorIds);

	Map<UUID, Long> mutualFriends(UUID viewerId, Collection<UUID> authorIds);

	List<EngagerRow> friendEngagers(UUID viewerId, Collection<UUID> postIds);

	Map<String, FormatRow> formats(UUID viewerId);
}
