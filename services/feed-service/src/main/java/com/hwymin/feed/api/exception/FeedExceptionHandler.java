package com.hwymin.feed.api.exception;

import com.hwymin.feed.api.dto.Problem;
import com.hwymin.feed.application.exception.FeedPostNotFoundException;
import com.hwymin.feed.application.exception.InvalidCursorException;
import com.hwymin.feed.application.exception.NotServedException;
import com.hwymin.feed.application.exception.OwnContentFeedbackException;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class FeedExceptionHandler {

	@ExceptionHandler(InvalidCursorException.class)
	ResponseEntity<Problem> invalidCursor(InvalidCursorException ex) {
		return ResponseEntity.badRequest().body(new Problem("INVALID_CURSOR", ex.getMessage()));
	}

	@ExceptionHandler(FeedPostNotFoundException.class)
	ResponseEntity<Problem> postNotFound(FeedPostNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new Problem("POST_NOT_FOUND", ex.getMessage()));
	}

	@ExceptionHandler(NotServedException.class)
	ResponseEntity<Problem> notServed(NotServedException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new Problem("NOT_SERVED", ex.getMessage()));
	}

	@ExceptionHandler(OwnContentFeedbackException.class)
	ResponseEntity<Problem> ownContent(OwnContentFeedbackException ex) {
		return ResponseEntity.badRequest().body(new Problem("OWN_CONTENT", ex.getMessage()));
	}

	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<Problem> status(ResponseStatusException ex) {
		String code = ex.getStatusCode().value() == 401 ? "UNAUTHORIZED" : "INVALID_REQUEST";
		return ResponseEntity.status(ex.getStatusCode()).body(new Problem(code, ex.getReason()));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<Problem> typeMismatch(MethodArgumentTypeMismatchException ex) {
		return ResponseEntity.badRequest().body(new Problem("INVALID_REQUEST", ex.getName() + " is invalid"));
	}

	/** post-service (called over OpenFeign) is down, timed out or answered an error. */
	@ExceptionHandler(FeignException.class)
	ResponseEntity<Problem> dependency(FeignException ex) {
		return ResponseEntity.status(503).body(new Problem("DEPENDENCY_UNAVAILABLE", "post-service is unavailable"));
	}
}
