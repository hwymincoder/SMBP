package com.hwymin.feed.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RankInsertRequest(UUID friendshipId, UUID triggerEventId, UUID userAId, UUID userBId, Long workflowKey,
		Instant rankedAt, long mutualFriends, List<Direction> directions) {

	public record Candidate(UUID postId, Instant createdAt, long reactions, long comments) {
	}

	public record Direction(UUID userId, UUID authorId, long reactionAffinity, long commentAffinity,
			List<Candidate> candidates) {
	}
}
