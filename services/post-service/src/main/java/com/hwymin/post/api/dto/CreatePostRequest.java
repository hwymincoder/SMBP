package com.hwymin.post.api.dto;

import java.util.UUID;

public record CreatePostRequest(UUID authorId, String content) {
}
