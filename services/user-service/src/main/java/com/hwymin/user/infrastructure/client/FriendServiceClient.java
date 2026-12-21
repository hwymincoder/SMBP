package com.hwymin.user.infrastructure.client;

import com.hwymin.user.application.exception.DependencyUnavailableException;
import com.hwymin.user.domain.port.BlockDirectory;
import feign.FeignException;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * Adapter from the {@link BlockDirectory} port to friend-service, over OpenFeign. Fails closed: if the block list
 * cannot be read the request answers {@code 503 DEPENDENCY_UNAVAILABLE} rather than risk showing a blocker to the
 * person they blocked.
 */
@Component
class FriendServiceClient implements BlockDirectory {

	private static final String DEPENDENCY = "friend-service";

	private final FriendFeignClient friends;

	FriendServiceClient(FriendFeignClient friends) {
		this.friends = friends;
	}

	@Override
	public Set<UUID> blockersOf(UUID userId) {
		FriendFeignClient.BlockerIds body;
		try {
			body = friends.blockedBy(userId);
		}
		catch (FeignException ex) {
			throw new DependencyUnavailableException(DEPENDENCY);
		}
		if (body == null || body.blockerIds() == null) {
			throw new DependencyUnavailableException(DEPENDENCY);
		}
		return Set.copyOf(body.blockerIds());
	}
}
