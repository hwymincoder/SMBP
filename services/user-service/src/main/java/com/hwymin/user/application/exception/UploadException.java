package com.hwymin.user.application.exception;

public class UploadException extends RuntimeException {

	private final int status;
	private final String code;

	public UploadException(int status, String code, String message) {
		super(message);
		this.status = status;
		this.code = code;
	}

	public int status() {
		return status;
	}

	public String code() {
		return code;
	}
}
