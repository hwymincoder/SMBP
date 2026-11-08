package com.hwymin.interaction.domain.event;

import java.time.Instant;
import java.util.UUID;

public record ReactionEventPayload(UUID reactionId, UUID userId, String targetType, UUID targetId, UUID targetOwnerId,
		String reactionType, Instant occurredAt) {
}
