package com.hwymin.core.http;

import com.hwymin.common.constants.ResponseMessage;
import com.hwymin.common.model.response.ApiResponse;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * @author Hà Văn Huy
 * @since 15/05/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResponseBuilder {
    
    /**
     * Create a success response with the provided message.
     *
     * @param message A message to include in the response.
     * @return A ResponseEntity of ApiResponse.
     */
    public static ResponseEntity<Object> okMessage(String message) {
        return ok(null, message);
    }
    
    /**
     * Create a success response.
     *
     * @return A ResponseEntity of ApiResponse.
     */
    public static ResponseEntity<Object> ok() {
        return ok(null);
    }
    
    /**
     * Create a success response with the provided data.
     *
     * @param data The data to include in the response.
     * @param <T>  The type of data.
     * @return A ResponseEntity of ApiResponse.
     */
    public static <T> ResponseEntity<Object> ok(T data) {
        return ok(data, ResponseMessage.SUCCESS);
    }
    
    /**
     * Create a success response with the provided data and message.
     *
     * @param data    The data to include in the response.
     * @param message A message to include in the response.
     * @param <T>     The type of data.
     * @return A ResponseEntity of ApiResponse.
     */
    public static <T> ResponseEntity<Object> ok(T data, String message) {
        return ok(data, HttpStatus.OK, message);
    }
    
    /**
     * Create a success response with the provided data, status, and message.
     *
     * @param data    The data to include in the response.
     * @param status  The HTTP status to set.
     * @param message A message to include in the response.
     * @param <T>     The type of data.
     * @return A ResponseEntity of ApiResponse.
     */
    public static <T> ResponseEntity<Object> ok(T data, HttpStatus status, String message) {
        return buildResponseEntityOk(data, status, message);
    }
    
    /**
     * Create a bad request response with the provided message.
     *
     * @param message A message to include in the response.
     * @return A ResponseEntity of ApiResponse.
     */
    public static ResponseEntity<Object> badRequestMessage(String message) {
        return badRequest(null, message);
    }
    
    /**
     * Create a bad request response.
     *
     * @return A ResponseEntity of ApiResponse.
     */
    public static ResponseEntity<Object> badRequest() {
        return badRequest(null);
    }
    
    /**
     * Create a bad request response with the provided data.
     *
     * @param data The data to include in the response.
     * @param <T>  The type of data.
     * @return A ResponseEntity of ApiResponse.
     */
    public static <T> ResponseEntity<Object> badRequest(T data) {
        return badRequest(data, ResponseMessage.BAD_REQUEST);
    }
    
    /**
     * Create a bad request response.
     *
     * @param data    The data to include in the response.
     * @param message A message to include in the response.
     * @param <T>     The type of data.
     * @return A ResponseEntity of ApiResponse.
     */
    public static <T> ResponseEntity<Object> badRequest(T data, String message) {
        return buildResponseEntity(data, HttpStatus.BAD_REQUEST, message);
    }
    
    /**
     * Create a response with no content.
     *
     * @return A ResponseEntity.
     */
    public static ResponseEntity<Object> noContent() {
        return ResponseEntity.noContent().build();
    }
    
    /**
     * Create a "not found" response.
     *
     * @return A ResponseEntity with a "not found" status.
     */
    public static ResponseEntity<Object> notFound() {
        return notFound(null);
    }
    
    /**
     * Create a "not found" response with the provided data.
     *
     * @param data The data to include in the response.
     * @param <T>  The type of data.
     * @return A ResponseEntity with a "not found" status.
     */
    public static <T> ResponseEntity<Object> notFound(T data) {
        return notFound(data, ResponseMessage.NOT_FOUND);
    }
    
    /**
     * Create a "not found" response with the provided data and custom message.
     *
     * @param data    The data to include in the response.
     * @param message A custom message to include in the response.
     * @param <T>     The type of data.
     * @return A ResponseEntity with a "not found" status.
     */
    public static <T> ResponseEntity<Object> notFound(T data, String message) {
        return buildResponseEntity(data, HttpStatus.NOT_FOUND, message);
    }
    
    /**
     * Create a response with status 500 Internal Server Error using a throwable.
     *
     * @param throwable The throwable to include in the response message.
     * @return A ResponseEntity of ApiResponse.
     */
    public static ResponseEntity<Object> error(Throwable throwable) {
        String message = throwable != null ? throwable.getMessage() : ResponseMessage.ERROR;
        return create(null, HttpStatus.INTERNAL_SERVER_ERROR, message);
    }
    
    /**
     * Creates an error response entity.
     *
     * @param status  the HTTP status to set in the response
     * @param message the error message to include in the response
     * @param error   the error details to include in the response
     * @return a ResponseEntity containing the error details
     */
    public static ResponseEntity<Object> error(HttpStatus status, String message, Object error) {
        return ResponseEntity.status(status)
                .body(buildErrorResponse(status, message, error));
    }
    
    /**
     * Creates an error response object.
     *
     * @param status  the HTTP status to set in the response
     * @param message the error message to include in the response
     * @param error   the error details to include in the response
     * @return an ApiResponse containing the error details
     */
    public static ApiResponse<Object> buildErrorResponse(HttpStatus status, String message, Object error) {
        return ApiResponse.builder()
                .status(status.value())
                .message(message)
                .error(error)
                .build();
    }
    
    /**
     * Create a response with the provided data, status, and message.
     *
     * @param data    The data to include in the response.
     * @param status  The HTTP status to set.
     * @param message A message to include in the response.
     * @param <T>     The type of data.
     * @return A ResponseEntity of ApiResponse.
     */
    public static <T> ResponseEntity<Object> create(T data, HttpStatus status, String message) {
        return buildResponseEntity(data, status, message);
    }
    
    // region Private Methods
    
    private static <T> ResponseEntity<Object> buildResponseEntity(T data, HttpStatus status, String message) {
        return ResponseEntity.status(status).body(buildApiResponse(data, status, message));
    }
    
    private static <T> ResponseEntity<Object> buildResponseEntityOk(T data, HttpStatus status, String message) {
        return ResponseEntity.ok().body(buildApiResponse(data, status, message));
    }
    
    private static <T> ApiResponse<T> buildApiResponse(T data, HttpStatus status, String message) {
        return ApiResponse.<T>builder()
                .status(status.value())
                .message(message)
                .data(data)
                .build();
    }
    
    // endregion
}
