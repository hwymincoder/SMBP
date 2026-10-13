package com.hwymin.user.application.exception;

/** Email đã xác minh từ trước: báo rõ thay vì 204 (OTP không còn để kiểm tra). Api dịch thành 409. */
public class EmailAlreadyVerifiedException extends RuntimeException {

	public EmailAlreadyVerifiedException() {
		super("email is already verified");
	}
}
