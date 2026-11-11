package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.ProfileDirectory;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Adapter from the {@link ProfileDirectory} port to user-service, over OpenFeign. Author profiles only decorate the
 * feed: if user-service fails the feed is still served, without them.
 */
@Component
class UserServiceClient implements ProfileDirectory {

	private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);

	private final UserFeignClient users;

	UserServiceClient(UserFeignClient users) {
		this.users = users;
	}

	@Override
	public Map<UUID, Profile> profiles(Collection<UUID> userIds) {
		if (userIds.isEmpty()) {
			return Map.of();
		}
		try {
			UserFeignClient.Profiles result = users.profiles(new UserFeignClient.ProfilesRequest(userIds));
			if (result == null || result.profiles() == null) {
				return Map.of();
			}
			return result.profiles().stream().collect(Collectors.toMap(Profile::id, Function.identity()));
		}
		catch (FeignException ex) {
			log.warn("Could not load author profiles: {}", ex.toString());
			return Map.of();
		}
	}
}
