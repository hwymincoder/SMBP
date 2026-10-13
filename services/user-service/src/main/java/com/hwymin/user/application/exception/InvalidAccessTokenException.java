package com.hwymin.user.application.exception;

/** Thiếu access token, sai chữ ký hoặc đã hết hạn. Api dịch thành 401. */
public class InvalidAccessTokenException extends RuntimeException {

	public InvalidAccessTokenException() {
		super("access token is missing, invalid or expired");
	}
}
