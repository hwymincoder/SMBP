package com.hwymin.notification.api.exception;

import com.hwymin.notification.api.dto.Problem;
import com.hwymin.notification.application.exception.ServiceException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class NotificationExceptionHandler {

	@ExceptionHandler(ServiceException.class)
	ResponseEntity<Problem> service(ServiceException ex) {
		return ResponseEntity.status(ex.status()).body(new Problem(ex.code(), ex.getMessage()));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<Problem> invalidInput(MethodArgumentTypeMismatchException ex) {
		return ResponseEntity.badRequest().body(new Problem("INVALID_REQUEST", ex.getName() + " is invalid"));
	}
}
