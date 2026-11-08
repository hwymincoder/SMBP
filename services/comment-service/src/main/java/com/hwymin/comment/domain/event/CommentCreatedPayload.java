package com.hwymin.comment.domain.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Payload của {@code comment.comment.created.v1}, phát cho cả bình luận gốc lẫn reply. Đủ để notification-service
 * dựng COMMENT_REPLIED (parentAuthorId) và COMMENT_MENTIONED (mentionedUserIds) mà không phải gọi ngược lại service này.
 *
 * @param parentId       NULL nếu là bình luận gốc
 * @param parentAuthorId tác giả bình luận cha; NULL nếu là bình luận gốc
 */
public record CommentCreatedPayload(UUID commentId, UUID postId, UUID authorId, UUID postAuthorId, UUID parentId,
		UUID parentAuthorId, List<UUID> mentionedUserIds, Instant createdAt) {
}
