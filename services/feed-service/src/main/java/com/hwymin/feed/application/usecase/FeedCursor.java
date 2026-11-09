package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.exception.InvalidCursorException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

record FeedCursor(UUID sessionId, int batch, int offset) {

	static FeedCursor start() {
		return new FeedCursor(UUID.randomUUID(), 0, 0);
	}

	String encode() {
		String raw = sessionId + "|" + batch + "|" + offset;
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	static FeedCursor decode(String encoded) {
		try {
			String[] parts = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8).split("\\|");
			FeedCursor cursor = new FeedCursor(UUID.fromString(parts[0]), Integer.parseInt(parts[1]),
					Integer.parseInt(parts[2]));
			if (cursor.batch() < 0 || cursor.offset() < 0) {
				throw new InvalidCursorException();
			}
			return cursor;
		}
		catch (RuntimeException ex) {
			throw new InvalidCursorException();
		}
	}
}
