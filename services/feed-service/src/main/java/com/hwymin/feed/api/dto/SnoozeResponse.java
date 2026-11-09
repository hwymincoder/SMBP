package com.hwymin.feed.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SnoozeResponse(UUID authorId, Instant until) {
}
