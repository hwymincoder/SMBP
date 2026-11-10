package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommentCreated(UUID commentId, UUID postId, UUID authorId, UUID postAuthorId, UUID parentAuthorId,
		List<UUID> mentionedUserIds, Instant createdAt) {
}
