package com.hwymin.comment.application.command;

import java.util.List;
import java.util.UUID;

/** Nội dung một bình luận mới (gốc hoặc reply). authorId lấy từ access token, không từ body. */
public record WriteCommentCommand(UUID authorId, String content, List<UUID> mentionedUserIds, List<MediaItem> media) {
}
