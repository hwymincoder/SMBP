package com.hwymin.user.application.exception;

/** Email không tồn tại hoặc sai mật khẩu (chung một lỗi). Api dịch thành 401. */
public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("email or password is incorrect");
	}
}
