package com.hwymin.feed.domain.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface RankingSignalStore {

	record PostMeta(UUID postId, UUID authorId, String visibility, Instant createdAt, Integer mediaCount,
			Integer contentLength, String format, Boolean bait) {
	}

	enum Label {
		REACTED,
		COMMENTED,
		HIDDEN
	}

	void upsertPost(PostMeta meta);

	void syncPost(PostMeta meta, long reactions, long comments);

	List<UUID> unsyncedPosts(int limit);

	void deletePost(UUID postId);

	void addReaction(UUID postId, UUID authorId, int delta, double velocity, Instant at);

	void addComment(UUID postId, UUID authorId, int delta, double velocity, Instant at);

	void addFeedbackCounts(UUID postId, int hides, int reports);

	void addImpression(UUID postId);

	void markEngager(UUID postId, UUID userId, Boolean reacted, int commentDelta, Instant at);

	void addAffinity(UUID viewerId, UUID authorId, double weight);

	void addNegative(UUID viewerId, UUID authorId, double weight);

	void addUnengagedImpression(UUID viewerId, UUID authorId);

	void deleteAffinityBetween(UUID a, UUID b);

	void addFormatActivity(UUID viewerId, String format, int impressions, int engagements, long dwellMs);

	void addFormatEngagement(UUID viewerId, UUID postId);

	void label(UUID viewerId, UUID postId, Label label);

	void clearLabel(UUID viewerId, UUID postId, Label label);
}
