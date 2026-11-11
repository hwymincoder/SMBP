package com.hwymin.notification.infrastructure.client;

import com.hwymin.notification.domain.port.ActorDirectory;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter from the {@link ActorDirectory} port to user-service, over OpenFeign. The actor's name and avatar are only
 * decoration: if user-service fails the notification is still stored, without them (as with the previous RestClient).
 */
@Component
class ActorServiceClient implements ActorDirectory {

	private static final Logger log = LoggerFactory.getLogger(ActorServiceClient.class);

	private final UserFeignClient users;

	ActorServiceClient(UserFeignClient users) {
		this.users = users;
	}

	@Override
	public Optional<Actor> find(UUID userId) {
		try {
			UserFeignClient.Profiles result = users.profiles(new UserFeignClient.ProfilesRequest(List.of(userId)));
			if (result == null || result.profiles() == null) {
				return Optional.empty();
			}
			return result.profiles().stream().findFirst().map(p -> new Actor(p.displayName(), p.avatarUrl()));
		}
		catch (FeignException ex) {
			log.warn("Could not load profile of {}: {}", userId, ex.toString());
			return Optional.empty();
		}
	}
}
