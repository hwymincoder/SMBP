package com.hwymin.comment.application.exception;

/** Không có bình luận, hoặc bình luận đã bị xoá (với thao tác cần bình luận còn sống). Api dịch thành 404. */
public class CommentNotFoundException extends RuntimeException {

	public CommentNotFoundException() {
		super("comment not found");
	}
}
