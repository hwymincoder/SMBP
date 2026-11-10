package com.hwymin.friend.api.controller;

import com.hwymin.friend.api.dto.FriendResponse;
import com.hwymin.friend.api.dto.PageResponse;
import com.hwymin.friend.application.exception.ServiceException;
import com.hwymin.friend.application.usecase.FriendshipUseCase;
import com.hwymin.friend.application.usecase.Page;
import com.hwymin.friend.application.usecase.RelationshipUseCase;
import com.hwymin.friend.domain.entity.Friendship;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/friends")
class FriendController {

	private static final int MAX_RELATIONSHIPS = 100;

	record RelationshipsRequest(List<UUID> userIds) {
	}

	private final FriendshipUseCase friendships;
	private final RelationshipUseCase relationships;

	FriendController(FriendshipUseCase friendships, RelationshipUseCase relationships) {
		this.friendships = friendships;
		this.relationships = relationships;
	}

	@GetMapping
	PageResponse<FriendResponse> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) UUID userId,
			@RequestParam(required = false) String cursor, @RequestParam(defaultValue = "20") int limit) {
		CurrentUser.requireLimit(limit);
		UUID viewerId = CurrentUser.of(jwt);
		Page<Friendship> page = friendships.list(userId == null ? viewerId : userId, viewerId,
				CurrentUser.blankToNull(cursor), limit);
		return new PageResponse<>(page.items().stream().map(FriendResponse::of).toList(), page.nextCursor());
	}

	@PostMapping("/relationships")
	Map<String, List<RelationshipUseCase.View>> relationships(@AuthenticationPrincipal Jwt jwt,
			@RequestBody RelationshipsRequest request) {
		if (request.userIds() == null || request.userIds().size() > MAX_RELATIONSHIPS) {
			throw ServiceException.badRequest("userIds must contain at most " + MAX_RELATIONSHIPS + " ids");
		}
		return Map.of("relationships", relationships.views(CurrentUser.of(jwt), request.userIds()));
	}

	@DeleteMapping("/{friendId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void unfriend(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID friendId) {
		friendships.unfriend(CurrentUser.of(jwt), friendId);
	}
}
