package com.hwymin.friend.api.dto;

import com.hwymin.friend.domain.entity.Friendship;

import java.time.Instant;
import java.util.UUID;

public record FriendResponse(UUID userId, Instant friendsSince) {

	public static FriendResponse of(Friendship friendship) {
		return new FriendResponse(friendship.getFriendId(), friendship.getCreatedAt());
	}
}
