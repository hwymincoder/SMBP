package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.InvalidCursorException;
import com.hwymin.comment.domain.entity.Comment;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Vị trí của bình luận cuối trang trước: (created_at, id). Có id để không bỏ sót/lặp khi nhiều bình luận trùng
 * created_at. Client coi là chuỗi mờ (base64url), chỉ gửi lại nguyên văn.
 */
record CommentCursor(Instant createdAt, UUID id) {

	private static final String SEPARATOR = "|";

	static CommentCursor after(Comment comment) {
		return new CommentCursor(comment.getCreatedAt(), comment.getId());
	}

	String encode() {
		String raw = createdAt + SEPARATOR + id;
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	static CommentCursor decode(String encoded) {
		try {
			String raw = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
			int at = raw.indexOf(SEPARATOR);
			if (at < 0) {
				throw new InvalidCursorException();
			}
			return new CommentCursor(Instant.parse(raw.substring(0, at)), UUID.fromString(raw.substring(at + 1)));
		}
		catch (InvalidCursorException ex) {
			throw ex;
		}
		catch (RuntimeException ex) {
			// Base64 sai, thời gian sai định dạng, UUID sai: đều là cursor không do server tạo ra.
			throw new InvalidCursorException();
		}
	}
}
