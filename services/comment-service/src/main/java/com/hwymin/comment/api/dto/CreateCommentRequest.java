package com.hwymin.comment.api.dto;

import java.util.List;
import java.util.UUID;

/** Dùng cho cả C-01 (bình luận) và C-02 (trả lời). Không có authorId: lấy từ access token. */
public record CreateCommentRequest(String content, List<UUID> mentionedUserIds, List<MediaRequest> media) {
}
