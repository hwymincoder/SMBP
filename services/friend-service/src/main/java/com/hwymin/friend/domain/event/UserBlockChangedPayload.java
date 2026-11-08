package com.hwymin.friend.domain.event;

import java.time.Instant;
import java.util.UUID;

public record UserBlockChangedPayload(UUID blockerId, UUID blockedId, Instant occurredAt) {
}
