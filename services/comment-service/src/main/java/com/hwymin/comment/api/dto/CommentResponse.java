package com.hwymin.comment.api.dto;

import com.hwymin.comment.application.usecase.CommentDetails;
import com.hwymin.comment.domain.entity.Comment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Bình luận đã xoá chỉ còn xuất hiện làm "chỗ giữ" cho các reply của nó: deleted = true, không lộ tác giả, nội dung,
 * mention hay ảnh.
 */
public record CommentResponse(UUID id, UUID postId, UUID parentId, UUID authorId, String content,
		List<UUID> mentionedUserIds, List<MediaResponse> media, int replyCount, boolean edited, Instant editedAt,
		boolean deleted, Instant createdAt, Instant updatedAt) {

	public static CommentResponse of(CommentDetails details) {
		Comment c = details.comment();
		if (c.isDeleted()) {
			return new CommentResponse(c.getId(), c.getPostId(), c.getParentId(), null, null, List.of(), List.of(),
					c.getReplyCount(), false, null, true, c.getCreatedAt(), c.getUpdatedAt());
		}
		return new CommentResponse(c.getId(), c.getPostId(), c.getParentId(), c.getAuthorId(), c.getContent(),
				c.getMentions(), details.media().stream().map(MediaResponse::of).toList(), c.getReplyCount(),
				c.isEdited(), c.getEditedAt(), false, c.getCreatedAt(), c.getUpdatedAt());
	}
}
