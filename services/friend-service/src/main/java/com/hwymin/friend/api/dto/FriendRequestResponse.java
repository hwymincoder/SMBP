package com.hwymin.friend.api.dto;

import com.hwymin.friend.domain.entity.FriendRequest;

import java.time.Instant;
import java.util.UUID;

public record FriendRequestResponse(UUID requestId, UUID fromUserId, UUID toUserId, String status, Instant createdAt) {

	public static FriendRequestResponse of(FriendRequest request) {
		return new FriendRequestResponse(request.getId(), request.getRequesterId(), request.getAddresseeId(),
				request.getStatus().name(), request.getCreatedAt());
	}
}
