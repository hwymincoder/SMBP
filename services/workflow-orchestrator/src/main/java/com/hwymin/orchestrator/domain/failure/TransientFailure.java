package com.hwymin.orchestrator.domain.failure;

/** Sự cố hạ tầng tạm thời (timeout, 503, connection refused): thử lại sau có thể sẽ được. */
public class TransientFailure extends RuntimeException {

	public TransientFailure(String message, Throwable cause) {
		super(message, cause);
	}

	public TransientFailure(String message) {
		super(message);
	}
}
