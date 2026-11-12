package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.PostNotFoundException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * C-03: bình luận gốc của một bài viết, cũ trước mới sau, phân trang bằng cursor. Chỉ người xem được bài viết mới đọc
 * được bình luận của nó. Giới hạn limit là kiểm tra đầu vào của API nên nằm ở controller.
 */
@Service
public class ListCommentsUseCase {

	private final CommentRepository comments;
	private final CommentAssembler assembler;
	private final PostVisibility posts;

	ListCommentsUseCase(CommentRepository comments, CommentAssembler assembler, PostVisibility posts) {
		this.comments = comments;
		this.assembler = assembler;
		this.posts = posts;
	}

	/** @param cursor nextCursor của trang trước; NULL = trang đầu */
	@Transactional(readOnly = true)
	public CommentPage list(UUID postId, UUID viewerId, String cursor, int limit) {
		posts.visibleTo(postId, viewerId).orElseThrow(PostNotFoundException::new);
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
