package com.hwymin.orchestrator.domain.failure;

public class BusinessFailure extends RuntimeException {

	private final String errorCode;

	public BusinessFailure(String errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public String errorCode() {
		return errorCode;
	}
}
