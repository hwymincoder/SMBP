package com.hwymin.post.application.usecase;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Visibility;

import java.util.List;

final class PostInput {

		static final int MAX_CONTENT = 5000;

		private PostInput() {
		}

		static String content(String content, boolean hasMedia) {
			String trimmed = content == null ? null : content.trim();
			if (trimmed == null || trimmed.isEmpty()) {
				if (!hasMedia) {
					throw ServiceException.badRequest("content or media is required");
				}
				return null;
			}
			if (trimmed.length() > MAX_CONTENT) {
				throw ServiceException.badRequest("content must be at most " + MAX_CONTENT + " characters");
			}
			return trimmed;
		}

		static Visibility visibility(String value, Visibility fallback) {
			if (value == null) {
				return fallback;
			}
			try {
				return Visibility.valueOf(value.trim().toUpperCase());
			}
			catch (IllegalArgumentException ex) {
				throw ServiceException.badRequest("visibility must be PUBLIC, FRIENDS or PRIVATE");
			}
		}

		static <T> List<T> orEmpty(List<T> list) {
			return list == null ? List.of() : list;
		}
}
