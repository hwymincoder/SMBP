package com.hwymin.notification.infrastructure.client;

import com.hwymin.notification.domain.port.ActorDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class ActorServiceClient implements ActorDirectory {

	private static final Logger log = LoggerFactory.getLogger(ActorServiceClient.class);

	record Profile(UUID id, String displayName, String avatarUrl) {
	}

	record Profiles(List<Profile> profiles) {
	}

	private final RestClient userRestClient;

	ActorServiceClient(RestClient userRestClient) {
		this.userRestClient = userRestClient;
	}

	@Override
	public Optional<Actor> find(UUID userId) {
		try {
			Profiles result = userRestClient.post().uri("/internal/users/profiles")
					.body(Map.of("userIds", List.of(userId))).retrieve().body(Profiles.class);
			return result.profiles().stream().findFirst().map(p -> new Actor(p.displayName(), p.avatarUrl()));
		}
		catch (RestClientException ex) {
			log.warn("Could not load profile of {}: {}", userId, ex.toString());
			return Optional.empty();
		}
	}
}
