package com.hwymin.interaction.application.exception;

public class ServiceException extends RuntimeException {

	private final int status;
	private final String code;

	public ServiceException(int status, String code, String message) {
		super(message);
		this.status = status;
		this.code = code;
	}

	public static ServiceException badRequest(String message) {
		return new ServiceException(400, "INVALID_REQUEST", message);
	}

	public int status() {
		return status;
	}

	public String code() {
		return code;
	}
}
