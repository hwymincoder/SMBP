package com.hwymin.comment.application.usecase;

import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.entity.CommentMedia;
import com.hwymin.comment.domain.repository.CommentMediaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Gắn ảnh vào bình luận và cắt trang. Dùng chung cho các use case đọc. */
@Component
class CommentAssembler {

	private final CommentMediaRepository media;

	CommentAssembler(CommentMediaRepository media) {
		this.media = media;
	}

	CommentDetails withMedia(Comment comment) {
		return withMedia(List.of(comment)).getFirst();
	}

	List<CommentDetails> withMedia(List<Comment> comments) {
		if (comments.isEmpty()) {
			return List.of();
		}
		List<UUID> ids = comments.stream().map(Comment::getId).toList();
		Map<UUID, List<CommentMedia>> byComment = media.findByCommentIdInOrderBySortOrderAsc(ids).stream()
				.collect(Collectors.groupingBy(CommentMedia::getCommentId));
		return comments.stream()
				.map(c -> new CommentDetails(c, byComment.getOrDefault(c.getId(), List.of())))
				.toList();
	}

	/** rows được truy vấn với LIMIT = limit + 1: có dòng thứ limit + 1 nghĩa là còn trang sau. */
	CommentPage page(List<Comment> rows, int limit) {
		boolean hasMore = rows.size() > limit;
		List<Comment> pageRows = hasMore ? rows.subList(0, limit) : rows;
		String next = hasMore ? CommentCursor.after(pageRows.getLast()).encode() : null;
		return new CommentPage(withMedia(pageRows), next);
	}
}
