package com.hwymin.post.domain.event;

import java.time.Instant;
import java.util.UUID;

public record PostCreatedPayload(UUID postId, UUID authorId, String content, String visibility, Instant createdAt,
		int mediaCount) {
}
