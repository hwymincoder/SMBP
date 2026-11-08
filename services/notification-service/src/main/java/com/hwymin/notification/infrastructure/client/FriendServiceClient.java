package com.hwymin.notification.infrastructure.client;

import com.hwymin.notification.domain.port.FriendDirectory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Component
class FriendServiceClient implements FriendDirectory {

	record FriendIds(List<UUID> friendIds) {
	}

	private final RestClient friendRestClient;

	FriendServiceClient(RestClient friendRestClient) {
		this.friendRestClient = friendRestClient;
	}

	@Override
	public List<UUID> friendIds(UUID userId) {
		return friendRestClient.get().uri(uri -> uri.path("/internal/friends/ids").queryParam("userId", userId).build())
				.retrieve().body(FriendIds.class).friendIds();
	}
}
