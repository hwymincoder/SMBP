package com.hwymin.comment.api.dto;

import com.hwymin.comment.application.usecase.CommentPage;

import java.util.List;

/** nextCursor NULL = hết; khác NULL thì gửi lại nguyên văn qua ?cursor= để lấy trang sau. */
public record CommentPageResponse(List<CommentResponse> items, String nextCursor) {

	public static CommentPageResponse of(CommentPage page) {
		return new CommentPageResponse(page.items().stream().map(CommentResponse::of).toList(), page.nextCursor());
	}
}
