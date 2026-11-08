package com.hwymin.notification.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReactionCreated(UUID userId, String targetType, UUID targetId, UUID targetOwnerId) {
}
