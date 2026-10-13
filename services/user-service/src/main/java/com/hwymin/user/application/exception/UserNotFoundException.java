package com.hwymin.user.application.exception;

/** Không có user (hoặc user chưa xác minh / bị khoá). Api dịch thành 404. */
public class UserNotFoundException extends RuntimeException {

	public UserNotFoundException() {
		super("user not found");
	}
}
