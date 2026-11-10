package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.web.client.RestClient;

import java.util.UUID;

public class FriendServiceClient {

	record Count(long count) {
	}

	private final RestClient rest;

	public FriendServiceClient(RestClient rest) {
		this.rest = rest;
	}

	public long mutualFriends(UUID userId, UUID friendId) {
		return ServiceCalls.call("friend-service", () -> rest.get()
				.uri(uri -> uri.path("/internal/friends/mutual-count").queryParam("userId", userId)
						.queryParam("friendId", friendId).build())
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("friend-service", result, false);
				})
				.body(Count.class)).count();
	}
}
