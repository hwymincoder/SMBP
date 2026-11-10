package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.ProfileDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class UserServiceClient implements ProfileDirectory {

	private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);

	record Profiles(List<Profile> profiles) {
	}

	private final RestClient userRestClient;

	UserServiceClient(RestClient userRestClient) {
		this.userRestClient = userRestClient;
	}

	@Override
	public Map<UUID, Profile> profiles(Collection<UUID> userIds) {
		if (userIds.isEmpty()) {
			return Map.of();
		}
		try {
			return userRestClient.post().uri("/internal/users/profiles").body(Map.of("userIds", userIds)).retrieve()
					.body(Profiles.class).profiles().stream()
					.collect(Collectors.toMap(Profile::id, Function.identity()));
		}
		catch (RestClientException ex) {
			log.warn("Could not load author profiles: {}", ex.toString());
			return Map.of();
		}
	}
}
