package com.hwymin.notification.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FriendshipCreated(UUID userId, UUID friendId, UUID acceptedBy) {
}
