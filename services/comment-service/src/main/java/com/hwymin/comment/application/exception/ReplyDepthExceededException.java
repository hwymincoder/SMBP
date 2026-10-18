package com.hwymin.comment.application.exception;

/** Reply chỉ một cấp: không trả lời vào một reply. Api dịch thành 400. */
public class ReplyDepthExceededException extends RuntimeException {

	public ReplyDepthExceededException() {
		super("cannot reply to a reply; reply to the root comment instead");
	}
}
