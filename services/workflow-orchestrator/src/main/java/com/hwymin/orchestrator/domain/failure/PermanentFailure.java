package com.hwymin.orchestrator.domain.failure;

/** Lỗi không bao giờ tự khỏi (400, 404, bug): thử lại y nguyên thì vẫn lỗi y nguyên. */
public class PermanentFailure extends RuntimeException {

	public PermanentFailure(String message) {
		super(message);
	}
}
