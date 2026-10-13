package com.hwymin.user.application.exception;

/** Tài khoản LOCKED hoặc DISABLED. Api dịch thành 403. */
public class AccountDisabledException extends RuntimeException {

	public AccountDisabledException() {
		super("account is locked or disabled");
	}
}
