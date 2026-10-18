package com.hwymin.comment.application.exception;

/** Cursor không phải giá trị server đã trả ra (sửa tay, cắt cụt...). Api dịch thành 400. */
public class InvalidCursorException extends RuntimeException {

	public InvalidCursorException() {
		super("cursor is invalid");
	}
}
