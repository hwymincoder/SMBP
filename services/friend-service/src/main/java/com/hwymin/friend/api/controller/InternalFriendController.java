package com.hwymin.friend.api.controller;

import com.hwymin.friend.application.usecase.FriendshipUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal/friends")
class InternalFriendController {

	private final FriendshipUseCase friendships;

	InternalFriendController(FriendshipUseCase friendships) {
		this.friendships = friendships;
	}

	@GetMapping("/relationship")
	FriendshipUseCase.Relationship relationship(@RequestParam UUID userId, @RequestParam UUID otherId) {
		return friendships.relationship(userId, otherId);
	}

	@GetMapping("/ids")
	Map<String, List<UUID>> ids(@RequestParam UUID userId) {
		return Map.of("friendIds", friendships.friendIds(userId));
	}

	@GetMapping("/mutual-count")
	Map<String, Long> mutualCount(@RequestParam UUID userId, @RequestParam UUID friendId) {
		return Map.of("count", friendships.mutualCount(userId, friendId));
	}
}
