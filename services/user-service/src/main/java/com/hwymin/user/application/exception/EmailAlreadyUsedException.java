package com.hwymin.user.application.exception;

/** Email đã có tài khoản. Api dịch thành 409. */
public class EmailAlreadyUsedException extends RuntimeException {

	public EmailAlreadyUsedException(String email) {
		super("email " + email + " is already registered");
	}
}
