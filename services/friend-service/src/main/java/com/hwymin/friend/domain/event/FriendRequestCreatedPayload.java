package com.hwymin.friend.domain.event;

import java.time.Instant;
import java.util.UUID;

public record FriendRequestCreatedPayload(UUID requestId, UUID fromUserId, UUID toUserId, Instant createdAt) {
}
