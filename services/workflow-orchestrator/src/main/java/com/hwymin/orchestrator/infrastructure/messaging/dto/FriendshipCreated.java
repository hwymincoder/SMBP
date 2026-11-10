package com.hwymin.orchestrator.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FriendshipCreated(UUID friendshipId, UUID userId, UUID friendId) {
}
