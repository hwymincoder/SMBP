package com.hwymin.friend.api.controller;

import com.hwymin.friend.api.dto.FriendRequestResponse;
import com.hwymin.friend.api.dto.PageResponse;
import com.hwymin.friend.api.dto.SendFriendRequest;
import com.hwymin.friend.application.exception.ServiceException;
import com.hwymin.friend.application.usecase.FriendRequestUseCase;
import com.hwymin.friend.application.usecase.Page;
import com.hwymin.friend.domain.entity.FriendRequest;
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

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/friends/requests")
class FriendRequestController {

	private final FriendRequestUseCase requests;

	FriendRequestController(FriendRequestUseCase requests) {
		this.requests = requests;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	FriendRequestResponse send(@AuthenticationPrincipal Jwt jwt, @RequestBody SendFriendRequest request) {
		return FriendRequestResponse.of(requests.send(CurrentUser.of(jwt), request.toUserId()));
	}

	@PostMapping("/{requestId}/accept")
	Map<String, UUID> accept(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID requestId) {
		return Map.of("friendshipId", requests.accept(requestId, CurrentUser.of(jwt)).getId());
	}

	@PostMapping("/{requestId}/decline")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void decline(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID requestId) {
		requests.decline(requestId, CurrentUser.of(jwt));
	}

	@DeleteMapping("/{requestId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID requestId) {
		requests.cancel(requestId, CurrentUser.of(jwt));
	}

	@GetMapping
	PageResponse<FriendRequestResponse> pending(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "INCOMING") String direction, @RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") int limit) {
		CurrentUser.requireLimit(limit);
		Page<FriendRequest> page = requests.pending(CurrentUser.of(jwt), parse(direction),
				CurrentUser.blankToNull(cursor), limit);
		return new PageResponse<>(page.items().stream().map(FriendRequestResponse::of).toList(), page.nextCursor());
	}

	private static FriendRequestUseCase.Direction parse(String direction) {
		try {
			return FriendRequestUseCase.Direction.valueOf(direction.toUpperCase());
		}
		catch (IllegalArgumentException ex) {
			throw ServiceException.badRequest("direction must be INCOMING or OUTGOING");
		}
	}
}
