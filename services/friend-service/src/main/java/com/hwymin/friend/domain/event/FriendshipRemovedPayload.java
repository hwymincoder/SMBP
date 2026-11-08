package com.hwymin.friend.domain.event;

import java.time.Instant;
import java.util.UUID;

public record FriendshipRemovedPayload(UUID userId, UUID friendId, Instant removedAt) {
}
