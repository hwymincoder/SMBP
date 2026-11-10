package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.InvalidCursorException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentCursorTest {

	@Test
	void roundTripsWithMicrosecondPrecision() {
		CommentCursor cursor = new CommentCursor(Instant.parse("2026-10-18T10:15:30.123456Z"), UUID.randomUUID());
		String encoded = cursor.encode();
		assertThat(encoded).doesNotContain("=", "+", "/");
		assertThat(CommentCursor.decode(encoded)).isEqualTo(cursor);
	}

	@Test
	void tamperedCursorIsRejected() {
		assertThatThrownBy(() -> CommentCursor.decode("not base64 !")).isInstanceOf(InvalidCursorException.class);
		assertThatThrownBy(() -> CommentCursor.decode(b64("no-separator"))).isInstanceOf(InvalidCursorException.class);
		assertThatThrownBy(() -> CommentCursor.decode(b64("yesterday|" + UUID.randomUUID())))
				.isInstanceOf(InvalidCursorException.class);
		assertThatThrownBy(() -> CommentCursor.decode(b64(Instant.now() + "|not-a-uuid")))
				.isInstanceOf(InvalidCursorException.class);
	}

	private static String b64(String raw) {
		return Base64.getUrlEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}
}
