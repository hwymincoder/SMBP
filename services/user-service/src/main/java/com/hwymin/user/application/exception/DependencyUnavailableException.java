package com.hwymin.user.application.exception;

/** Another service this request depends on is down, timed out or answered an error. Api dịch thành 503. */
public class DependencyUnavailableException extends RuntimeException {

	public DependencyUnavailableException(String service) {
		super(service + " is unavailable");
	}
}
