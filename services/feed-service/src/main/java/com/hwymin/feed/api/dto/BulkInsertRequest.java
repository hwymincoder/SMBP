package com.hwymin.feed.api.dto;

import java.util.List;
import java.util.UUID;

public record BulkInsertRequest(UUID userId, UUID authorId, List<UUID> postIds, Long workflowKey) {
}
