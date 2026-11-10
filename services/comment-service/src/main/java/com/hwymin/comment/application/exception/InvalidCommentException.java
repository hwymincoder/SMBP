package com.hwymin.comment.application.exception;

/** Nội dung, mention hoặc ảnh không hợp lệ. Api dịch thành 400 kèm lý do. */
public class InvalidCommentException extends RuntimeException {

	public InvalidCommentException(String message) {
		super(message);
	}
}
