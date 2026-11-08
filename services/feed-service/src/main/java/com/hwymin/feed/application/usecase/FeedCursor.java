package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.exception.InvalidCursorException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

record FeedCursor(double rank, Instant createdAt, UUID postId) {

	String encode() {
		String raw = rank + "|" + createdAt + "|" + postId;
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	static FeedCursor decode(String encoded) {
		try {
			String[] parts = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8).split("\\|");
			return new FeedCursor(Double.parseDouble(parts[0]), Instant.parse(parts[1]), UUID.fromString(parts[2]));
		}
		catch (RuntimeException ex) {
			throw new InvalidCursorException();
		}
	}
}
