package com.hwymin.post.api.dto;

import java.util.List;
import java.util.UUID;

public record CreatePostRequest(String content, String visibility, List<UUID> mediaIds) {
}
