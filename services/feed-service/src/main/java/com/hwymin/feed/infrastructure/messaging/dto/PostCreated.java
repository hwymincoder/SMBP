package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PostCreated(UUID postId, UUID authorId, String content, String visibility, Instant createdAt,
		Integer mediaCount) {
}
