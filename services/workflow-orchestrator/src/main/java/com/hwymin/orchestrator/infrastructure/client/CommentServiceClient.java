package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CommentServiceClient {

	record Counts(Map<String, Long> counts) {
	}

	record Count(long count) {
	}

	private final RestClient rest;

	public CommentServiceClient(RestClient rest) {
		this.rest = rest;
	}

	public Map<String, Long> commentCounts(List<String> postIds) {
		if (postIds.isEmpty()) {
			return Map.of();
		}
		return ServiceCalls.call("comment-service", () -> rest.post().uri("/internal/comments/counts")
				.body(Map.of("postIds", postIds)).retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("comment-service", result, false);
				})
				.body(Counts.class)).counts();
	}

	public long affinity(UUID userId, UUID authorId, int days) {
		return ServiceCalls.call("comment-service", () -> rest.get()
				.uri(uri -> uri.path("/internal/comments/affinity").queryParam("userId", userId)
						.queryParam("authorId", authorId).queryParam("days", days).build())
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("comment-service", result, false);
				})
				.body(Count.class)).count();
	}
}
