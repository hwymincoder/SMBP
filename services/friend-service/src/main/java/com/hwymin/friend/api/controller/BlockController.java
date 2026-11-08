package com.hwymin.friend.api.controller;

import com.hwymin.friend.application.usecase.BlockUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/blocks")
class BlockController {

	record BlockedUser(UUID userId, Instant blockedAt) {
	}

	private final BlockUseCase blocks;

	BlockController(BlockUseCase blocks) {
		this.blocks = blocks;
	}

	@GetMapping
	Map<String, List<BlockedUser>> list(@AuthenticationPrincipal Jwt jwt) {
		return Map.of("items", blocks.blockedBy(CurrentUser.of(jwt)).stream()
				.map(block -> new BlockedUser(block.getBlockedId(), block.getCreatedAt())).toList());
	}

	@PostMapping("/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void block(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
		blocks.block(CurrentUser.of(jwt), userId);
	}

	@DeleteMapping("/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
		blocks.unblock(CurrentUser.of(jwt), userId);
	}
}
