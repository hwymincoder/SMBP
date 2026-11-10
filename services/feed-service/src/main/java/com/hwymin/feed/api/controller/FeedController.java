package com.hwymin.feed.api.controller;

import com.hwymin.feed.api.dto.SignalsRequest;
import com.hwymin.feed.api.dto.SignalsResponse;
import com.hwymin.feed.api.dto.SnoozeResponse;
import com.hwymin.feed.application.usecase.ClientSignalsUseCase;
import com.hwymin.feed.application.usecase.ExplainPostUseCase;
import com.hwymin.feed.application.usecase.FeedFeedbackUseCase;
import com.hwymin.feed.application.usecase.FeedPage;
import com.hwymin.feed.application.usecase.ReadFeedUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/feed")
class FeedController {

	private static final int MAX_LIMIT = 50;
	private static final int MAX_SIGNALS = 50;

	private final ReadFeedUseCase feed;
	private final ClientSignalsUseCase signals;
	private final FeedFeedbackUseCase feedback;
	private final ExplainPostUseCase explain;

	FeedController(ReadFeedUseCase feed, ClientSignalsUseCase signals, FeedFeedbackUseCase feedback,
			ExplainPostUseCase explain) {
		this.feed = feed;
		this.signals = signals;
		this.feedback = feedback;
		this.explain = explain;
	}

	@GetMapping
	FeedPage read(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") int limit) {
		if (limit < 1 || limit > MAX_LIMIT) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and " + MAX_LIMIT);
		}
		return feed.read(userId(jwt), cursor == null || cursor.isBlank() ? null : cursor, limit);
	}

	@PostMapping("/signals")
	@ResponseStatus(HttpStatus.ACCEPTED)
	SignalsResponse signals(@AuthenticationPrincipal Jwt jwt, @RequestBody SignalsRequest request) {
		if (request.events() == null || request.events().isEmpty() || request.events().size() > MAX_SIGNALS) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"events is required, at most " + MAX_SIGNALS + " per request");
		}
		List<ClientSignalsUseCase.Signal> events = request.events().stream().map(e -> {
			if (e.postId() == null || e.type() == null || !ClientSignalsUseCase.TYPES.contains(e.type())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"each event needs postId and a type in " + ClientSignalsUseCase.TYPES);
			}
			return new ClientSignalsUseCase.Signal(e.postId(), e.type(), e.dwellMs() == null ? 0 : e.dwellMs());
		}).toList();
		return new SignalsResponse(events.size(), signals.record(userId(jwt), events));
	}

	@PostMapping("/posts/{postId}/hide")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void hide(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
		feedback.hide(userId(jwt), postId);
	}

	@DeleteMapping("/posts/{postId}/hide")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void unhide(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
		feedback.unhide(userId(jwt), postId);
	}

	@PostMapping("/posts/{postId}/report")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void report(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
		feedback.report(userId(jwt), postId);
	}

	@GetMapping("/posts/{postId}/explanation")
	ExplainPostUseCase.Explanation explanation(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
		return explain.explain(userId(jwt), postId);
	}

	@PostMapping("/authors/{authorId}/snooze")
	SnoozeResponse snooze(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID authorId) {
		return new SnoozeResponse(authorId, feedback.snooze(userId(jwt), authorId));
	}

	@DeleteMapping("/authors/{authorId}/snooze")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void unsnooze(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID authorId) {
		feedback.unsnooze(userId(jwt), authorId);
	}

	private static UUID userId(Jwt jwt) {
		try {
			return UUID.fromString(jwt.getSubject());
		}
		catch (RuntimeException ex) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "token subject is not a user id");
		}
	}
}
