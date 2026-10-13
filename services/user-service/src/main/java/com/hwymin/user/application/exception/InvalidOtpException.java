package com.hwymin.user.application.exception;

/** Sai mã, hoặc email không tồn tại. Api dịch thành 400. */
public class InvalidOtpException extends RuntimeException {

	public InvalidOtpException() {
		super("otp is invalid");
	}
}
