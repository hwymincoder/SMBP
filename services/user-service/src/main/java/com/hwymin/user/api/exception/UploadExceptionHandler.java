package com.hwymin.user.api.exception;

import com.hwymin.user.api.dto.Problem;
import com.hwymin.user.application.exception.UploadException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
class UploadExceptionHandler {

	@ExceptionHandler(UploadException.class)
	ResponseEntity<Problem> upload(UploadException ex) {
		return ResponseEntity.status(ex.status()).body(new Problem(ex.code(), ex.getMessage()));
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	ResponseEntity<Problem> tooLarge(MaxUploadSizeExceededException ex) {
		return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
				.body(new Problem("FILE_TOO_LARGE", "file must be at most 10 MB"));
	}

	@ExceptionHandler(MissingServletRequestPartException.class)
	ResponseEntity<Problem> missingFile(MissingServletRequestPartException ex) {
		return ResponseEntity.badRequest().body(new Problem("INVALID_REQUEST", "file is required"));
	}
}
