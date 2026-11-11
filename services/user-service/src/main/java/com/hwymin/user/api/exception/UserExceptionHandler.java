package com.hwymin.user.api.exception;

import com.hwymin.user.api.dto.Problem;
import com.hwymin.user.application.exception.AccountDisabledException;
import com.hwymin.user.application.exception.DependencyUnavailableException;
import com.hwymin.user.application.exception.EmailAlreadyUsedException;
import com.hwymin.user.application.exception.EmailAlreadyVerifiedException;
import com.hwymin.user.application.exception.EmailNotVerifiedException;
import com.hwymin.user.application.exception.InvalidAccessTokenException;
import com.hwymin.user.application.exception.InvalidCredentialsException;
import com.hwymin.user.application.exception.InvalidOtpException;
import com.hwymin.user.application.exception.InvalidRefreshTokenException;
import com.hwymin.user.application.exception.OtpExpiredException;
import com.hwymin.user.application.exception.TooManyAttemptsException;
import com.hwymin.user.application.exception.UserNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class UserExceptionHandler {

	@ExceptionHandler(EmailAlreadyUsedException.class)
	ResponseEntity<Problem> emailAlreadyUsed(EmailAlreadyUsedException ex) {
		return problem(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED", ex);
	}

	@ExceptionHandler(EmailAlreadyVerifiedException.class)
	ResponseEntity<Problem> emailAlreadyVerified(EmailAlreadyVerifiedException ex) {
		return problem(HttpStatus.CONFLICT, "EMAIL_ALREADY_VERIFIED", ex);
	}

	@ExceptionHandler(InvalidOtpException.class)
	ResponseEntity<Problem> invalidOtp(InvalidOtpException ex) {
		return problem(HttpStatus.BAD_REQUEST, "OTP_INVALID", ex);
	}

	@ExceptionHandler(OtpExpiredException.class)
	ResponseEntity<Problem> otpExpired(OtpExpiredException ex) {
		return problem(HttpStatus.BAD_REQUEST, "OTP_EXPIRED", ex);
	}

	@ExceptionHandler(TooManyAttemptsException.class)
	ResponseEntity<Problem> tooManyAttempts(TooManyAttemptsException ex) {
		return problem(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", ex);
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	ResponseEntity<Problem> invalidCredentials(InvalidCredentialsException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex);
	}

	@ExceptionHandler(EmailNotVerifiedException.class)
	ResponseEntity<Problem> emailNotVerified(EmailNotVerifiedException ex) {
		return problem(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", ex);
	}

	@ExceptionHandler(AccountDisabledException.class)
	ResponseEntity<Problem> accountDisabled(AccountDisabledException ex) {
		return problem(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", ex);
	}

	@ExceptionHandler(InvalidRefreshTokenException.class)
	ResponseEntity<Problem> invalidRefreshToken(InvalidRefreshTokenException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_INVALID", ex);
	}

	@ExceptionHandler(InvalidAccessTokenException.class)
	ResponseEntity<Problem> invalidAccessToken(InvalidAccessTokenException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex);
	}

	@ExceptionHandler(DependencyUnavailableException.class)
	ResponseEntity<Problem> dependencyUnavailable(DependencyUnavailableException ex) {
		return problem(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", ex);
	}

	@ExceptionHandler(UserNotFoundException.class)
	ResponseEntity<Problem> userNotFound(UserNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex);
	}

	/** Lỗi validate từ RequestValidator (400 "email is invalid"...): trả kèm lý do thay vì body mặc định không có message. */
	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<Problem> invalidInput(ResponseStatusException ex) {
		return ResponseEntity.status(ex.getStatusCode()).body(new Problem("INVALID_REQUEST", ex.getReason()));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<Problem> malformedBody(HttpMessageNotReadableException ex) {
		return ResponseEntity.badRequest().body(new Problem("MALFORMED_JSON", "request body is not valid JSON"));
	}

	private static ResponseEntity<Problem> problem(HttpStatus status, String code, RuntimeException ex) {
		return ResponseEntity.status(status).body(new Problem(code, ex.getMessage()));
	}
}
