package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** C-04: reply của một bình luận, cũ trước mới sau. Bình luận cha đã xoá vẫn liệt kê được reply (giữ luồng). */
@Service
public class ListRepliesUseCase {

	private final CommentRepository comments;
	private final CommentAssembler assembler;

	public ListRepliesUseCase(CommentRepository comments, CommentAssembler assembler) {
		this.comments = comments;
		this.assembler = assembler;
	}

	/** @param cursor nextCursor của trang trước; NULL = trang đầu */
	@Transactional(readOnly = true)
	public CommentPage list(UUID commentId, String cursor, int limit) {
		if (!comments.existsById(commentId)) {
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
