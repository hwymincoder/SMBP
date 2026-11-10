package com.hwymin.friend.api.controller;

import com.hwymin.friend.application.exception.ServiceException;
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
			throw new ServiceException(401, "UNAUTHORIZED", "token subject is not a user id");
		}
	}

	static void requireLimit(int limit) {
		if (limit < 1 || limit > MAX_LIMIT) {
			throw ServiceException.badRequest("limit must be between 1 and " + MAX_LIMIT);
		}
	}

	static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
