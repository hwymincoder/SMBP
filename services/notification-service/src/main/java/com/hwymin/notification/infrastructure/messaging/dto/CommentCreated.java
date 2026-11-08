package com.hwymin.notification.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommentCreated(UUID commentId, UUID postId, UUID authorId, UUID postAuthorId, UUID parentId,
		UUID parentAuthorId, List<UUID> mentionedUserIds) {
}
