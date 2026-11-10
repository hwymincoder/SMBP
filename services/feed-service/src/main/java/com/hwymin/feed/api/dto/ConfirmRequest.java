package com.hwymin.feed.api.dto;

import java.util.UUID;

public record ConfirmRequest(UUID userAId, UUID userBId, Long workflowKey) {
}
