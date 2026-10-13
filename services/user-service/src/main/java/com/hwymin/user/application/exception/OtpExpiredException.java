package com.hwymin.user.application.exception;

/** Chưa gửi mã hoặc mã đã hết hạn. Api dịch thành 400. */
public class OtpExpiredException extends RuntimeException {

	public OtpExpiredException() {
		super("otp expired, request a new one");
	}
}
