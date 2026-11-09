package com.hwymin.feed.application.exception;

public class FeedPostNotFoundException extends RuntimeException {

	public FeedPostNotFoundException() {
		super("post is not in this feed");
	}
}
