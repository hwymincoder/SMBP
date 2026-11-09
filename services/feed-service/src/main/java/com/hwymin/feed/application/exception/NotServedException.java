package com.hwymin.feed.application.exception;

public class NotServedException extends RuntimeException {

	public NotServedException() {
		super("post was not served in this feed");
	}
}
