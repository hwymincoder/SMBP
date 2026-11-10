package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PostChanged(UUID postId, UUID authorId, String visibility, Instant createdAt, String content,
		Integer mediaCount) {
}
