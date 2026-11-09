package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommentDeleted(UUID commentId, UUID postId, UUID authorId, UUID postAuthorId, Instant deletedAt) {
}
