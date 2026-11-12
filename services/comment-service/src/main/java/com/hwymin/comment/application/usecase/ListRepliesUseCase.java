package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * C-04: reply của một bình luận, cũ trước mới sau. Bình luận cha đã xoá vẫn liệt kê được reply (giữ luồng). Bình luận
 * nằm trên bài viết người gọi không xem được thì coi như không tồn tại.
 */
@Service
public class ListRepliesUseCase {

	private final CommentRepository comments;
	private final CommentAssembler assembler;
	private final PostVisibility posts;

	ListRepliesUseCase(CommentRepository comments, CommentAssembler assembler, PostVisibility posts) {
		this.comments = comments;
		this.assembler = assembler;
		this.posts = posts;
	}

	/** @param cursor nextCursor của trang trước; NULL = trang đầu */
	@Transactional(readOnly = true)
	public CommentPage list(UUID commentId, UUID viewerId, String cursor, int limit) {
		Comment parent = comments.findById(commentId).orElseThrow(CommentNotFoundException::new);
		if (posts.visibleTo(parent.getPostId(), viewerId).isEmpty()) {
			throw new CommentNotFoundException();
		}
		List<Comment> rows;
		if (cursor == null) {
			rows = comments.findRepliesFirstPage(commentId, limit + 1);
		}
		else {
			CommentCursor after = CommentCursor.decode(cursor);
			rows = comments.findRepliesAfter(commentId, after.createdAt(), after.id(), limit + 1);
		}
		return assembler.page(rows, limit);
	}
}
