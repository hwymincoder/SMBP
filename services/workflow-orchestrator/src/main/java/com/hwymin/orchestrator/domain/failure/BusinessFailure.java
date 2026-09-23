package com.hwymin.orchestrator.domain.failure;

/** Quy tắc nghiệp vụ từ chối (ví dụ user bị khoá). Không phải sự cố, cũng không phải bug. */
public class BusinessFailure extends RuntimeException {

	private final String errorCode;

	public BusinessFailure(String errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	/** Trùng errorCode của error boundary event trong BPMN. */
	public String errorCode() {
		return errorCode;
	}
}
