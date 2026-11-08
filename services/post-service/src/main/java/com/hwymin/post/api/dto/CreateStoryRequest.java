package com.hwymin.post.api.dto;

import java.util.UUID;

public record CreateStoryRequest(String caption, UUID mediaId, String visibility) {
}
