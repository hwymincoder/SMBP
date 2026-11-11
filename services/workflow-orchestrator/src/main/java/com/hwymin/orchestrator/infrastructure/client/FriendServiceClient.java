package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.stereotype.Component;

import java.util.UUID;

/** friend-service over OpenFeign, for the mutual-friends worker. Failures are mapped by {@link ServiceCalls}. */
@Component
public class FriendServiceClient {

	private final FriendFeignClient friends;

	FriendServiceClient(FriendFeignClient friends) {
		this.friends = friends;
	}

	public long mutualFriends(UUID userId, UUID friendId) {
		return ServiceCalls.call("friend-service", () -> friends.mutualCount(userId, friendId)).count();
	}
}
