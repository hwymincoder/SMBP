package com.hwymin.feed.application.exception;

public class OwnContentFeedbackException extends RuntimeException {

	public OwnContentFeedbackException() {
		super("feedback cannot target your own content");
	}
}
