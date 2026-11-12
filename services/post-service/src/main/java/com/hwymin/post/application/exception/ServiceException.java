package com.hwymin.post.application.exception;

public class ServiceException extends RuntimeException {

		private final int status;
		private final String code;

		public ServiceException(int status, String code, String message) {
			super(message);
			this.status = status;
			this.code = code;
		}

		public static ServiceException badRequest(String message) {
			return new ServiceException(400, "INVALID_REQUEST", message);
		}

		public static ServiceException unauthorized(String message) {
			return new ServiceException(401, "UNAUTHORIZED", message);
		}

		public static ServiceException forbidden(String code, String message) {
			return new ServiceException(403, code, message);
		}

		public static ServiceException postNotFound() {
			return new ServiceException(404, "POST_NOT_FOUND", "post not found");
		}

		public static ServiceException storyNotFound() {
			return new ServiceException(404, "STORY_NOT_FOUND", "story not found");
		}

		public static ServiceException unavailable(String dependency) {
			return new ServiceException(503, "DEPENDENCY_UNAVAILABLE", dependency + " is unavailable");
		}

		public int status() {
			return status;
		}

		public String code() {
			return code;
		}
}
