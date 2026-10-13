package com.hwymin.user.application.exception;

/** Refresh token không tồn tại, đã thu hồi hoặc đã hết hạn. Api dịch thành 401. */
public class InvalidRefreshTokenException extends RuntimeException {

	public InvalidRefreshTokenException() {
		super("refresh token is invalid or expired");
	}
}
