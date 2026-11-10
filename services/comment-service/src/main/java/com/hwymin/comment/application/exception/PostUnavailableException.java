package com.hwymin.comment.application.exception;

public class PostUnavailableException extends RuntimeException {

	public PostUnavailableException() {
		super("post-service is unavailable");
	}
}
