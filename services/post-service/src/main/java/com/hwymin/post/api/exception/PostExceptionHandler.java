package com.hwymin.post.api.exception;

import com.hwymin.post.api.dto.Problem;
import com.hwymin.post.application.exception.ServiceException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
class PostExceptionHandler {

		@ExceptionHandler(ServiceException.class)
		ResponseEntity<Problem> service(ServiceException ex) {
			return ResponseEntity.status(ex.status()).body(new Problem(ex.code(), ex.getMessage()));
		}

		@ExceptionHandler(MaxUploadSizeExceededException.class)
		ResponseEntity<Problem> tooLarge(MaxUploadSizeExceededException ex) {
			return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
					.body(new Problem("FILE_TOO_LARGE", "file must be at most 10 MB"));
		}

		@ExceptionHandler({ MissingServletRequestParameterException.class, MissingServletRequestPartException.class,
				MethodArgumentTypeMismatchException.class })
		ResponseEntity<Problem> invalidInput(Exception ex) {
			return ResponseEntity.badRequest().body(new Problem("INVALID_REQUEST", "request parameters are invalid"));
		}

		@ExceptionHandler(HttpMessageNotReadableException.class)
		ResponseEntity<Problem> malformedBody(HttpMessageNotReadableException ex) {
			return ResponseEntity.badRequest().body(new Problem("MALFORMED_JSON", "request body is not valid JSON"));
		}

		@ExceptionHandler(DataIntegrityViolationException.class)
		ResponseEntity<Problem> conflict(DataIntegrityViolationException ex) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(new Problem("MEDIA_ALREADY_USED", "media is already attached"));
		}
}
