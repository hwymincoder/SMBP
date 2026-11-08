package com.hwymin.feed.application.command;

import com.hwymin.feed.domain.ranking.RankingPolicy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RankInsertCommand(UUID friendshipId, UUID triggerEventId, UUID userAId, UUID userBId, long workflowKey,
		Instant rankedAt, long mutualFriends, List<Direction> directions) {

	public record Direction(UUID userId, UUID authorId, long reactionAffinity, long commentAffinity,
			List<RankingPolicy.Candidate> candidates) {
	}
}
