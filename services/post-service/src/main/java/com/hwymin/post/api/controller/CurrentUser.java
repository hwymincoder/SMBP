package com.hwymin.post.api.controller;

import com.hwymin.post.application.exception.ServiceException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

final class CurrentUser {

		static final int MAX_LIMIT = 50;

		private CurrentUser() {
		}

		static UUID of(Jwt jwt) {
			try {
				return UUID.fromString(jwt.getSubject());
			}
			catch (RuntimeException ex) {
				throw ServiceException.unauthorized("token subject is not a user id");
			}
		}

		static void requireLimit(int limit) {
			requireLimit(limit, MAX_LIMIT);
		}

		static void requireLimit(int limit, int max) {
			if (limit < 1 || limit > max) {
				throw ServiceException.badRequest("limit must be between 1 and " + max);
			}
		}

		static String blankToNull(String value) {
			return value == null || value.isBlank() ? null : value;
		}
}
