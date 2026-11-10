package com.hwymin.comment.application.usecase;

import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * C-03: bình luận gốc của một bài viết, cũ trước mới sau, phân trang bằng cursor. Giới hạn limit là kiểm tra đầu vào
 * của API nên nằm ở controller.
 */
@Service
public class ListCommentsUseCase {

	private final CommentRepository comments;
	private final CommentAssembler assembler;

	public ListCommentsUseCase(CommentRepository comments, CommentAssembler assembler) {
		this.comments = comments;
		this.assembler = assembler;
	}

	/** @param cursor nextCursor của trang trước; NULL = trang đầu */
	@Transactional(readOnly = true)
	public CommentPage list(UUID postId, String cursor, int limit) {
		List<Comment> rows;
		if (cursor == null) {
			rows = comments.findRootsFirstPage(postId, limit + 1);
		}
		else {
			CommentCursor after = CommentCursor.decode(cursor);
			rows = comments.findRootsAfter(postId, after.createdAt(), after.id(), limit + 1);
		}
		return assembler.page(rows, limit);
	}
}
