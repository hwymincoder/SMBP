package com.hwymin.feed.application.command;

import java.time.Instant;
import java.util.UUID;

public record FanOutPostCreatedCommand(UUID eventId, UUID postId, UUID authorId, String visibility, Instant createdAt) {
}
