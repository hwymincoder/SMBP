package com.hwymin.post.api.dto;

import java.util.List;
import java.util.UUID;

public record BackfillResponse(List<UUID> postIds) {
}
