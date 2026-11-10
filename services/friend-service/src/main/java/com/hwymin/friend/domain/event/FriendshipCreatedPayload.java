package com.hwymin.friend.domain.event;

import java.time.Instant;
import java.util.UUID;

public record FriendshipCreatedPayload(UUID friendshipId, UUID userId, UUID friendId, UUID acceptedBy, Instant createdAt) {
}
