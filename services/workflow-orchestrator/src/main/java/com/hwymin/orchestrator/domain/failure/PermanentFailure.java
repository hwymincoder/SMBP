package com.hwymin.orchestrator.domain.failure;

public class PermanentFailure extends RuntimeException {

	public PermanentFailure(String message) {
		super(message);
	}
}
