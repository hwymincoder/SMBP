package com.hwymin.friend.application.usecase;

import com.hwymin.friend.application.exception.ServiceException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

record PageCursor(Instant at, UUID id) {

	String encode() {
		String raw = at + "|" + id;
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	static PageCursor decode(String encoded) {
		try {
			String raw = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
			int separator = raw.indexOf('|');
			return new PageCursor(Instant.parse(raw.substring(0, separator)), UUID.fromString(raw.substring(separator + 1)));
		}
		catch (RuntimeException ex) {
			throw new ServiceException(400, "INVALID_CURSOR", "cursor is invalid");
		}
	}
}
