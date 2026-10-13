package com.hwymin.user.application.exception;

/** Đúng mật khẩu nhưng chưa xác minh email. Api dịch thành 403. */
public class EmailNotVerifiedException extends RuntimeException {

	public EmailNotVerifiedException() {
		super("email is not verified");
	}
}
