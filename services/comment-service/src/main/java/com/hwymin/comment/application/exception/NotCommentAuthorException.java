package com.hwymin.comment.application.exception;

/** Chỉ tác giả được sửa/xoá bình luận của mình. Api dịch thành 403. */
public class NotCommentAuthorException extends RuntimeException {

	public NotCommentAuthorException() {
		super("only the author can change this comment");
	}
}
