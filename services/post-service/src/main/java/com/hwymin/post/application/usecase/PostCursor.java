package com.hwymin.post.application.usecase;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Post;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

record PostCursor(Instant createdAt, UUID id) {

		static PostCursor after(Post post) {
			return new PostCursor(post.getCreatedAt(), post.getId());
		}

		String encode() {
			String raw = createdAt + "|" + id;
			return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
		}

		static PostCursor decode(String encoded) {
			try {
				String raw = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
				int at = raw.indexOf('|');
				return new PostCursor(Instant.parse(raw.substring(0, at)), UUID.fromString(raw.substring(at + 1)));
			}
			catch (RuntimeException ex) {
				throw new ServiceException(400, "INVALID_CURSOR", "cursor is invalid");
			}
		}
}
