package com.hwymin.feed.api.controller;

import com.hwymin.feed.application.usecase.FeedPage;
import com.hwymin.feed.application.usecase.ReadFeedUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/feed")
class FeedController {

	private static final int MAX_LIMIT = 50;

	private final ReadFeedUseCase feed;

	FeedController(ReadFeedUseCase feed) {
		this.feed = feed;
	}

	@GetMapping
	FeedPage read(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") int limit) {
		if (limit < 1 || limit > MAX_LIMIT) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and " + MAX_LIMIT);
		}
		UUID userId;
		try {
			userId = UUID.fromString(jwt.getSubject());
		}
		catch (RuntimeException ex) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "token subject is not a user id");
		}
		return feed.read(userId, jwt.getClaimAsString("user_type"), cursor == null || cursor.isBlank() ? null : cursor,
				limit);
	}
}
