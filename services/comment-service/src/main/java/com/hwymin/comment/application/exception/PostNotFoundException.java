package com.hwymin.comment.application.exception;

public class PostNotFoundException extends RuntimeException {

	public PostNotFoundException() {
		super("post not found");
	}
}
