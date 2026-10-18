package com.hwymin.comment.api.dto;

import java.util.UUID;

public record CommentCountResponse(UUID postId, int count) {
}