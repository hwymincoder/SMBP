package com.hwymin.comment.api.exception;

import com.hwymin.comment.api.dto.Problem;
import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.application.exception.InvalidCommentException;
import com.hwymin.comment.application.exception.InvalidCursorException;
import com.hwymin.comment.application.exception.NotCommentAuthorException;
import com.hwymin.comment.application.exception.PostNotFoundException;
import com.hwymin.comment.application.exception.PostUnavailableException;
import com.hwymin.comment.application.exception.ReplyDepthExceededException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class CommentExceptionHandler {

	@ExceptionHandler(CommentNotFoundException.class)
	ResponseEntity<Problem> notFound(CommentNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", ex);
	}

	@ExceptionHandler(PostNotFoundException.class)
	ResponseEntity<Problem> postNotFound(PostNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", ex);
	}

	@ExceptionHandler(PostUnavailableException.class)
	ResponseEntity<Problem> postUnavailable(PostUnavailableException ex) {
		return problem(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", ex);
	}

	@ExceptionHandler(NotCommentAuthorException.class)
	ResponseEntity<Problem> notAuthor(NotCommentAuthorException ex) {
		return problem(HttpStatus.FORBIDDEN, "NOT_COMMENT_AUTHOR", ex);
	}

	@ExceptionHandler(ReplyDepthExceededException.class)
	ResponseEntity<Problem> replyDepth(ReplyDepthExceededException ex) {
		return problem(HttpStatus.BAD_REQUEST, "REPLY_DEPTH_EXCEEDED", ex);
	}

	@ExceptionHandler(InvalidCommentException.class)
	ResponseEntity<Problem> invalidComment(InvalidCommentException ex) {
		return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", ex);
	}

	@ExceptionHandler(InvalidCursorException.class)
	ResponseEntity<Problem> invalidCursor(InvalidCursorException ex) {
		return problem(HttpStatus.BAD_REQUEST, "INVALID_CURSOR", ex);
	}

	/** Người khác vừa sửa/xoá cùng bình luận (@Version). Tải lại rồi thử lại là đủ. */
	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	ResponseEntity<Problem> concurrentChange(ObjectOptimisticLockingFailureException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(new Problem("CONCURRENT_MODIFICATION", "comment was changed by another request, reload and retry"));
	}

	/** Lỗi validate ở controller (limit...) và token có sub không phải UUID. */
	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<Problem> invalidInput(ResponseStatusException ex) {
		String code = ex.getStatusCode().value() == 401 ? "UNAUTHORIZED" : "INVALID_REQUEST";
		return ResponseEntity.status(ex.getStatusCode()).body(new Problem(code, ex.getReason()));
	}

	/** postId/commentId không phải UUID, limit không phải số. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<Problem> typeMismatch(MethodArgumentTypeMismatchException ex) {
		return ResponseEntity.badRequest().body(new Problem("INVALID_REQUEST", ex.getName() + " is invalid"));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<Problem> malformedBody(HttpMessageNotReadableException ex) {
		return ResponseEntity.badRequest().body(new Problem("MALFORMED_JSON", "request body is not valid JSON"));
	}

	private static ResponseEntity<Problem> problem(HttpStatus status, String code, RuntimeException ex) {
		return ResponseEntity.status(status).body(new Problem(code, ex.getMessage()));
	}
}
