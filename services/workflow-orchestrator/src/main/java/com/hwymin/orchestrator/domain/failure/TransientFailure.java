package com.hwymin.orchestrator.domain.failure;

public class TransientFailure extends RuntimeException {

	public TransientFailure(String message, Throwable cause) {
		super(message, cause);
	}

	public TransientFailure(String message) {
		super(message);
	}
}
