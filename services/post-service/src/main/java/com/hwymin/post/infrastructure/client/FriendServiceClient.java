package com.hwymin.post.infrastructure.client;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.port.RelationshipPort;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

@Component
class FriendServiceClient implements RelationshipPort {

	record FriendIds(List<UUID> friendIds) {
	}

	private final RestClient friendRestClient;

	FriendServiceClient(RestClient friendRestClient) {
		this.friendRestClient = friendRestClient;
	}

	@Override
	public Relationship between(UUID userId, UUID otherId) {
		try {
			return friendRestClient.get()
					.uri(uri -> uri.path("/internal/friends/relationship").queryParam("userId", userId)
							.queryParam("otherId", otherId).build())
					.retrieve().body(Relationship.class);
		}
		catch (RestClientException ex) {
			throw ServiceException.unavailable("friend-service");
		}
	}

	@Override
	public List<UUID> friendIds(UUID userId) {
		try {
			return friendRestClient.get()
					.uri(uri -> uri.path("/internal/friends/ids").queryParam("userId", userId).build())
					.retrieve().body(FriendIds.class).friendIds();
		}
		catch (RestClientException ex) {
			throw ServiceException.unavailable("friend-service");
		}
	}
}
