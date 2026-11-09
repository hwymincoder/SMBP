package com.hwymin.comment.domain.event;

import java.time.Instant;
import java.util.UUID;

public record CommentDeletedPayload(UUID commentId, UUID postId, UUID authorId, UUID postAuthorId, UUID parentId,
		Instant deletedAt) {
}
