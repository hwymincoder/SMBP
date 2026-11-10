package com.hwymin.comment.api.controller;

import com.hwymin.comment.api.dto.CreateCommentRequest;
import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.application.command.WriteCommentCommand;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Phần dùng chung của hai controller: lấy người gọi từ token, kiểm limit, đổi request thành command. */
final class RequestMapper {

	static final int DEFAULT_LIMIT = 20;
	static final int MAX_LIMIT = 50;

	private RequestMapper() {
	}

	/** sub của access token là userId (docs/AUTH.md). Chữ ký, issuer, hạn dùng đã được Spring Security kiểm trước đó. */
	static UUID currentUser(Jwt jwt) {
		try {
			return UUID.fromString(jwt.getSubject());
		}
		catch (RuntimeException ex) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "token subject is not a user id");
		}
	}

	static void requireLimit(int limit) {
		if (limit < 1 || limit > MAX_LIMIT) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and " + MAX_LIMIT);
		}
	}

	static WriteCommentCommand toCommand(UUID authorId, CreateCommentRequest request) {
		return new WriteCommentCommand(authorId, request.content(), request.mentionedUserIds(),
				request.media() == null ? null
						: request.media().stream()
								.map(m -> m == null ? null
										: new MediaItem(m.mediaId(), m.url(), m.mediaType(), m.width(), m.height()))
								.toList());
	}
}
