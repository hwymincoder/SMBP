package com.hwymin.feed.application.exception;

public class InvalidCursorException extends RuntimeException {

	public InvalidCursorException() {
		super("cursor is invalid");
	}
}
