package com.hwymin.interaction.api.dto;

import com.hwymin.interaction.domain.entity.Reaction;

import java.time.Instant;
import java.util.UUID;

public record ReactionUserResponse(UUID userId, String reactionType, Instant reactedAt) {

	public static ReactionUserResponse of(Reaction reaction) {
		return new ReactionUserResponse(reaction.getUserId(), reaction.getReactionType().name(), reaction.getCreatedAt());
	}
}
