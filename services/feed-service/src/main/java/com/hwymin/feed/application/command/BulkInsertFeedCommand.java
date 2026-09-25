package com.hwymin.feed.application.command;

import java.util.List;
import java.util.UUID;

/** Đầu vào của use case backfill feed. Tách thành command vì use case có hơn 3 tham số. */
public record BulkInsertFeedCommand(UUID userId, UUID authorId, List<UUID> postIds, long workflowKey) {
}
