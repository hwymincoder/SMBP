package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

public class PostServiceClient {

	record BackfillResponse(List<UUID> postIds) {
	}

	private final RestClient rest;

	public PostServiceClient(RestClient rest) {
		this.rest = rest;
	}

	public List<UUID> recentPostIds(UUID authorId, int limit) {
		BackfillResponse response = ServiceCalls.call("post-service", () -> rest.get()
				.uri(uri -> uri.path("/internal/posts/backfill").queryParam("authorId", authorId)
						.queryParam("limit", limit).build())
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("post-service", result, false);
				})
				.body(BackfillResponse.class));
		return response.postIds();
	}
}
