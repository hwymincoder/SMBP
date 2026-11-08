package com.hwymin.post.domain.event;

import java.time.Instant;
import java.util.UUID;

public record PostDeletedPayload(UUID postId, UUID authorId, Instant deletedAt) {
}
