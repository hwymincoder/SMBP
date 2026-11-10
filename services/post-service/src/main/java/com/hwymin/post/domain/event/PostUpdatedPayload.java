package com.hwymin.post.domain.event;

import java.time.Instant;
import java.util.UUID;

public record PostUpdatedPayload(UUID postId, UUID authorId, String visibility, Instant createdAt, Instant updatedAt,
		String content, int mediaCount) {
}
