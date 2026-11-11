package com.hwymin.notification.infrastructure.client;

import com.hwymin.notification.domain.port.FriendDirectory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Adapter from the {@link FriendDirectory} port to friend-service, over OpenFeign. Failures are not swallowed: the
 * Kafka listener that needs the friend list fails, is retried and ends in the DLT, as with the previous RestClient.
 */
@Component
class FriendServiceClient implements FriendDirectory {

	private final FriendFeignClient friends;

	FriendServiceClient(FriendFeignClient friends) {
		this.friends = friends;
	}

	@Override
	public List<UUID> friendIds(UUID userId) {
		return friends.friendIds(userId).friendIds();
	}
}
