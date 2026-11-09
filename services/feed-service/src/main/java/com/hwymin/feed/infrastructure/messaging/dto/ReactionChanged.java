package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReactionChanged(UUID userId, String targetType, UUID targetId, UUID targetOwnerId, String reactionType,
		Instant occurredAt) {
}
