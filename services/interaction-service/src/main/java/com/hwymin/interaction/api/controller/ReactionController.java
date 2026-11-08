package com.hwymin.interaction.api.controller;

import com.hwymin.interaction.api.dto.ReactRequest;
import com.hwymin.interaction.api.dto.ReactionPageResponse;
import com.hwymin.interaction.api.dto.ReactionUserResponse;
import com.hwymin.interaction.api.dto.SummaryRequest;
import com.hwymin.interaction.application.exception.ServiceException;
import com.hwymin.interaction.application.usecase.ReactUseCase;
import com.hwymin.interaction.application.usecase.ReadReactionsUseCase;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reactions")
class ReactionController {

	private static final int MAX_LIMIT = 50;

	private final ReactUseCase react;
	private final ReadReactionsUseCase read;

	ReactionController(ReactUseCase react, ReadReactionsUseCase read) {
		this.react = react;
		this.read = read;
	}

	@PutMapping
	ReactUseCase.Result react(@AuthenticationPrincipal Jwt jwt, @RequestBody ReactRequest request) {
		if (request.targetId() == null) {
			throw ServiceException.badRequest("targetId is required");
		}
		return react.react(currentUser(jwt), RequestParser.targetType(request.targetType()), request.targetId(),
				RequestParser.reactionType(request.reactionType()));
	}

	@PostMapping("/summary")
	List<ReadReactionsUseCase.TargetSummary> summary(@AuthenticationPrincipal Jwt jwt,
			@RequestBody SummaryRequest request) {
		return read.summary(RequestParser.targets(request.targets()), currentUser(jwt));
	}

	@GetMapping
	ReactionPageResponse list(@RequestParam String targetType, @RequestParam UUID targetId,
			@RequestParam(required = false) String type, @RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") int limit) {
		if (limit < 1 || limit > MAX_LIMIT) {
			throw ServiceException.badRequest("limit must be between 1 and " + MAX_LIMIT);
		}
		String filter = type == null || type.isBlank() ? null : RequestParser.reactionType(type).name();
		ReadReactionsUseCase.ReactionPage page = read.list(RequestParser.targetType(targetType), targetId, filter,
				cursor == null || cursor.isBlank() ? null : cursor, limit);
		return new ReactionPageResponse(page.items().stream().map(ReactionUserResponse::of).toList(), page.nextCursor());
	}

	private static UUID currentUser(Jwt jwt) {
		try {
			return UUID.fromString(jwt.getSubject());
		}
		catch (RuntimeException ex) {
			throw new ServiceException(401, "UNAUTHORIZED", "token subject is not a user id");
		}
	}
}
