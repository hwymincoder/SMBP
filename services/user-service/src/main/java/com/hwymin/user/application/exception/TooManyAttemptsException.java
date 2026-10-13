package com.hwymin.user.application.exception;

/** Vượt số lần thử cho mã hiện tại (VerifyEmailUseCase.MAX_ATTEMPTS). Api dịch thành 429. */
public class TooManyAttemptsException extends RuntimeException {

	public TooManyAttemptsException() {
		super("too many attempts, request a new otp");
	}
}
